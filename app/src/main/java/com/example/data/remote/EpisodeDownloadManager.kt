package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.data.local.DownloadDao
import com.example.data.local.DownloadStatus
import com.example.data.local.DownloadedEpisodeEntity
import com.example.data.model.AnimeDonghuaSeries
import com.example.data.model.EpisodeItem
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request

class EpisodeDownloadManager(
    context: Context,
    private val downloadDao: DownloadDao,
) {
    private val downloadsDir = File(context.applicationContext.filesDir, "downloads").apply {
        if (!exists()) mkdirs()
    }

    private val client = OkHttpClient.Builder().build()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    fun observeDownloads(): Flow<List<DownloadedEpisodeEntity>> =
        downloadDao.observeAllDownloads()

    fun startDownload(
        series: AnimeDonghuaSeries,
        episode: EpisodeItem,
        onCompletedXp: () -> Unit,
    ) {
        val key = "${series.id}_${episode.id}"
        if (activeJobs[key]?.isActive == true) return

        val targetFile = File(downloadsDir, "$key.mp4")
        val tempFile = File(downloadsDir, "$key.tmp")

        val job = scope.launch {
            try {
                downloadDao.upsert(
                    DownloadedEpisodeEntity(
                        episodeKey = key,
                        seriesId = series.id,
                        episodeId = episode.id,
                        episodeNumber = episode.number,
                        seriesTitle = series.title,
                        episodeTitle = episode.title,
                        categoryName = series.category.label,
                        videoUrl = episode.videoUrl,
                        localFilePath = targetFile.absolutePath,
                        totalBytes = 0L,
                        downloadedBytes = 0L,
                        status = DownloadStatus.DOWNLOADING.name,
                        createdAtMillis = System.currentTimeMillis(),
                    )
                )

                val request = Request.Builder().url(episode.videoUrl).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }
                    val body = response.body ?: throw IllegalStateException("Response body kosong")
                    val totalBytes = body.contentLength().coerceAtLeast(0L)
                    var downloaded = 0L
                    var lastReportTime = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastReportTime >= 250L) {
                                    lastReportTime = now
                                    downloadDao.updateProgress(
                                        episodeKey = key,
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes,
                                        status = DownloadStatus.DOWNLOADING.name,
                                    )
                                }
                            }
                            output.flush()
                        }
                    }

                    if (targetFile.exists()) targetFile.delete()
                    if (!tempFile.renameTo(targetFile)) {
                        tempFile.copyTo(targetFile, overwrite = true)
                        tempFile.delete()
                    }

                    val finalSize = targetFile.length().coerceAtLeast(downloaded)
                    downloadDao.updateProgress(
                        episodeKey = key,
                        downloadedBytes = finalSize,
                        totalBytes = finalSize,
                        status = DownloadStatus.COMPLETED.name,
                    )
                    onCompletedXp()
                }
            } catch (e: CancellationException) {
                tempFile.delete()
                downloadDao.deleteByKey(key)
                throw e
            } catch (e: Exception) {
                Log.e("DownloadManager", "Gagal mengunduh $key", e)
                tempFile.delete()
                downloadDao.updateProgress(
                    episodeKey = key,
                    downloadedBytes = 0L,
                    totalBytes = 0L,
                    status = DownloadStatus.FAILED.name,
                )
            } finally {
                activeJobs.remove(key)
            }
        }
        activeJobs[key] = job
    }

    fun cancelOrDeleteDownload(episodeKey: String) {
        activeJobs.remove(episodeKey)?.cancel()
        scope.launch {
            val existing = downloadDao.getByKey(episodeKey)
            existing?.localFilePath?.let { path ->
                runCatching { File(path).delete() }
            }
            runCatching { File(downloadsDir, "$episodeKey.tmp").delete() }
            runCatching { File(downloadsDir, "$episodeKey.mp4").delete() }
            downloadDao.deleteByKey(episodeKey)
        }
    }
}
