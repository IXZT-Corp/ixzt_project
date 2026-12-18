package com.example.core

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val code = (rootError as? FirebaseFirestoreException)?.code?.name ?: rootError.javaClass.simpleName
    val isSignedIn = FirebaseAuth.getInstance().currentUser != null
    val rawMessage = if (BuildConfig.DEBUG) {
        PiiMasker.sanitize(rootError.message ?: rootError.toString())
    } else {
        "Firestore operation failed ($code)"
    }
    val safePath = PiiMasker.maskPath(path)

    val errorInfoJson = JSONObject().apply {
        put("code", code)
        put("error", rawMessage)
        put("operationType", operationType.value)
        put("path", safePath)
        put("authenticated", isSignedIn)
    }

    val jsonString = errorInfoJson.toString()
    if (BuildConfig.DEBUG) {
        Log.e("FirestoreError", "Firestore Error: $jsonString")
    } else {
        Log.w("FirestoreError", "Operation=${operationType.value} code=$code path=$safePath")
    }
    return jsonString
}
