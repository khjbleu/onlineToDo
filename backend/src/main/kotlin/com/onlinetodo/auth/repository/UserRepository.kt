package com.onlinetodo.auth.repository

import com.onlinetodo.auth.entity.AuthProvider
import com.onlinetodo.auth.entity.User
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface UserRepository : JpaRepository<User, Long> {
    fun findByEmailAndDeletedAtIsNull(email: String): Optional<User>
    fun findByProviderAndProviderIdAndDeletedAtIsNull(provider: AuthProvider, providerId: String): Optional<User>
    fun existsByEmailAndDeletedAtIsNull(email: String): Boolean
}
