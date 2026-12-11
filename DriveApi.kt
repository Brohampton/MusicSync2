package com.billy.drivesync

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class AuthExpiredException : IOException("Google rejected the sign-in token")

data class DriveItem(
    val id: String,
    val name: String,
    val mimeType: String,
    val md5: String?,
    val size: Long,
) {
    val isFolder: Boolean get() = mimeType == FOLDER_MIME

    companion object {
        const val FOLDER_MIME = "application/vnd.google-apps.folder"
    }
}

/** A song in Drive plus the subfolder path it lives in, relative to the synced folder ("" or "Rock/Album/"). */
data class RemoteSong(val item: DriveItem, val relDir: String)

/** Minimal Google Drive v3 REST client (plain HTTP, no Google client library needed). */
object DriveApi {
    private const val FILES = "https://www.googleapis.com/drive/v3/files"

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun open(url: String, token: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("Authorization", "Bearer $token")
        c.connectTimeout = 20_000
        c.readTimeout = 60_000
        val code = c.responseCode
        if (code == 401) {
            c.disconnect()
            throw AuthExpiredException()
        }
        if (code !in 200..299) {
            val body = runCatching { c.errorStream?.bufferedReader()?.use { it.readText() } }.getOrNull()
            c.disconnect()
            throw IOException("Google Drive error $code: ${body?.take(300)}")
        }
        return c
    }

    /** Lists what's directly inside a folder. Use "root" for the top of My Drive. */
    fun listChildren(token: String, folderId: String, foldersOnly: Boolean = false): List<DriveItem> {
        val out = ArrayList<DriveItem>()
        var pageToken: String? = null
        do {
            var q = "'$folderId' in parents and trashed=false"
            if (foldersOnly) q += " and mimeType='${DriveItem.FOLDER_MIME}'"
            val url = StringBuilder(FILES)
                .append("?q=").append(enc(q))
                .append("&fields=").append(enc("nextPageToken,files(id,name,mimeType,md5Checksum,size)"))
                .append("&orderBy=").append(enc("folder,name"))
                .append("&pageSize=1000&supportsAllDrives=true&includeItemsFromAllDrives=true")
            if (pageToken != null) url.append("&pageToken=").append(enc(pageToken))

            val c = open(url.toString(), token)
            val json = try {
                JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            } finally {
                c.disconnect()
            }
            val files = json.optJSONArray("files")
            if (files != null) {
                for (i in 0 until files.length()) {
                    val f = files.getJSONObject(i)
                    out += DriveItem(
                        id = f.getString("id"),
                        name = f.getString("name"),
                        mimeType = f.optString("mimeType"),
                        md5 = f.optString("md5Checksum").ifEmpty { null },
                        size = f.optString("size").toLongOrNull() ?: 0L,
                    )
                }
            }
            pageToken = json.optString("nextPageToken").ifEmpty { null }
        } while (pageToken != null)
        return out
    }

    /** Every audio file in the folder and all of its subfolders. */
    fun listSongs(token: String, rootId: String): List<RemoteSong> {
        val songs = ArrayList<RemoteSong>()
        val queue = ArrayDeque<Pair<String, String>>()
        val seen = HashSet<String>()
        queue.addLast(rootId to "")
        seen.add(rootId)
        while (queue.isNotEmpty()) {
            val (folderId, relDir) = queue.removeFirst()
            for (item in listChildren(token, folderId)) {
                if (item.isFolder) {
                    if (seen.add(item.id)) queue.addLast(item.id to relDir + MediaFiles.sanitize(item.name) + "/")
                } else if (MediaFiles.isAudio(item.name, item.mimeType)) {
                    songs += RemoteSong(item, relDir)
                }
            }
        }
        return songs
    }

    /** Opens the file's contents for download. Caller must read and disconnect. */
    fun openDownload(token: String, fileId: String): HttpURLConnection =
        open("$FILES/${enc(fileId)}?alt=media&supportsAllDrives=true", token)
}
