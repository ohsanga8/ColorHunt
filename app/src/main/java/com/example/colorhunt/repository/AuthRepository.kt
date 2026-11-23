package com.example.colorhunt.repository

import com.example.colorhunt.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val usersCollection = db.collection("users")

    fun getCurrentUid(): String? = auth.currentUser?.uid

    fun isLoggedIn(): Boolean = auth.currentUser != null

    /**
     * 이메일/비밀번호 회원가입 + Firestore users/{uid} 기본 UserProfile 생성
     */
    suspend fun signUp(
        email: String,
        password: String,
        nickname: String
    ): Result<UserProfile> = runCatching {
        val authResult = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val uid = authResult.user?.uid ?: error("회원가입 후 UID를 가져오지 못했습니다.")

        val profile = UserProfile(
            uid = uid,
            email = email.trim(),
            nickname = nickname.trim(),
            totalCollected = 0,
            collectedColorIds = emptyList()
        )
        usersCollection.document(uid).set(profile).await()
        profile
    }

    /**
     * 로그인 후 UserProfile 반환 (혹시 문서가 없으면 기본 문서 생성)
     */
    suspend fun signIn(
        email: String,
        password: String
    ): Result<UserProfile> = runCatching {
        val authResult = auth.signInWithEmailAndPassword(email.trim(), password).await()
        val uid = authResult.user?.uid ?: error("로그인 후 UID를 가져오지 못했습니다.")

        val snapshot = usersCollection.document(uid).get().await()
        if (snapshot.exists()) {
            snapshot.toObject(UserProfile::class.java)
                ?: UserProfile(uid = uid, email = email.trim())
        } else {
            val fallback = UserProfile(
                uid = uid,
                email = email.trim(),
                nickname = email.substringBefore("@")
            )
            usersCollection.document(uid).set(fallback).await()
            fallback
        }
    }

    /**
     * 현재 로그인한 사용자 프로필 조회
     */
    suspend fun getCurrentUserProfile(): Result<UserProfile> = runCatching {
        val uid = getCurrentUid() ?: error("로그인된 사용자가 없습니다.")
        val snapshot = usersCollection.document(uid).get().await()
        snapshot.toObject(UserProfile::class.java)
            ?: error("사용자 프로필 문서를 찾을 수 없습니다.")
    }

    fun signOut() {
        auth.signOut()
    }
}