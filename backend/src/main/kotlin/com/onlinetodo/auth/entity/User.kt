package com.onlinetodo.auth.entity

import com.onlinetodo.common.entity.BaseTimeEntity
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "users")
class User(

    @Column(nullable = false, unique = true)
    var email: String,

    @Column
    var password: String? = null,

    @Column(nullable = false, length = 100)
    var name: String,

    @Column(name = "profile_image_url", length = 500)
    var profileImageUrl: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var provider: AuthProvider = AuthProvider.LOCAL,

    @Column(name = "provider_id")
    var providerId: String? = null,

    @Column(name = "fcm_token", length = 500)
    var fcmToken: String? = null,

    @Column(name = "deleted_at")
    var deletedAt: LocalDateTime? = null

) : BaseTimeEntity() {

    fun isDeleted(): Boolean = deletedAt != null

    fun softDelete() {
        deletedAt = LocalDateTime.now()
        email = "deleted_${id}_${System.currentTimeMillis()}@deleted.com"
    }
}

enum class AuthProvider {
    LOCAL, GOOGLE, NAVER, KAKAO
}
