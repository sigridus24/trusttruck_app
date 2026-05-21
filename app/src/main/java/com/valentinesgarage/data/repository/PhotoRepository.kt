package com.valentinesgarage.data.repository

import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.util.UUID

class PhotoRepository {
    private val storage = FirebaseStorage.getInstance()
    private val storageRef = storage.reference.child("check_in_photos")

    suspend fun uploadPhotos(checkInId: String, uris: List<Uri>): List<String> {
        return uris.map { uri ->
            val fileName = "${checkInId}_${UUID.randomUUID()}.jpg"
            val fileRef = storageRef.child(fileName)
            fileRef.putFile(uri).await()
            fileRef.downloadUrl.await().toString()
        }
    }
}
