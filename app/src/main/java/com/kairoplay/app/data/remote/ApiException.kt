package com.kairoplay.app.data.remote

/** Server membalas, tetapi payload tidak dapat dipakai oleh aplikasi. */
class ApiException(message: String) : Exception(message)
