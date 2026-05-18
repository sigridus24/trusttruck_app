package com.valentinesgarage.data.repository

import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import java.util.UUID

/**
 * Handles uploading condition photos to Firebase Storage and returning
 * their public download URLs so they can be stored in Firestore / Room.
 *
 * Storage path:  check_in_photos/{checkInId}/{uuid}.jpg
 */
class PhotoRepository {

    private val storage = FirebaseStorage.getInstance()

    /**
     * Uploads a list of local file [uris] to Firebase Storage under the given [checkInId].
     * Returns a list of download URLs in the same order.
     * Any individual upload failure is logged and skipped (not fatal).
     */
    suspend fun uploadPhotos(checkInId: String, uris: List<Uri>): List<String> {
        val downloadUrls = mutableListOf<String>()
        uris.forEach { uri ->
            try {
                val fileName = "${UUID.randomUUID()}.jpg"
                val ref = storage.reference
                    .child("check_in_photos/$checkInId/$fileName")
                ref.putFile(uri).await()
                val url = ref.downloadUrl.await().toString()
                downloadUrls.add(url)
            } catch (e: Exception) {
                Timber.e(e, "Failed to upload photo: $uri")
                // Continue with remaining photos
            }
        }
        return downloadUrls
    }

    /**
     * Deletes all photos stored under a given [checkInId].
     * Used if a check-in is cancelled after photos were uploaded.
     */
    suspend fun deletePhotos(checkInId: String) {
        try {
            val folderRef = storage.reference.child("check_in_photos/$checkInId")
            val items = folderRef.listAll().await()
            items.items.forEach { it.delete().await() }
        } catch (e: Exception) {
            Timber.e(e, "Failed to delete photos for checkIn: $checkInId")
        }
    }
}
