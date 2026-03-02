package com.onlinetodo.common.service

import com.onlinetodo.common.exception.InvalidRequestException
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.util.UUID

@Service
class FileStorageService(
    @Value("\${file.upload-dir}") private val uploadDir: String,
    @Value("\${file.max-size}") private val maxSize: Long
) {

    private val allowedContentTypes = setOf(
        "image/jpeg", "image/png", "image/gif", "image/webp"
    )

    fun storeFile(file: MultipartFile): String {
        if (file.isEmpty) throw InvalidRequestException("파일이 비어있습니다")
        if (file.size > maxSize) throw InvalidRequestException("파일 크기가 10MB를 초과합니다")
        if (file.contentType !in allowedContentTypes) {
            throw InvalidRequestException("허용되지 않는 파일 형식입니다. (JPEG, PNG, GIF, WebP만 가능)")
        }

        val originalFileName = file.originalFilename ?: "unknown"
        val extension = originalFileName.substringAfterLast('.', "jpg")
        val storedFileName = "${UUID.randomUUID()}.$extension"

        val uploadPath = Paths.get(uploadDir)
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath)
        }

        val targetPath = uploadPath.resolve(storedFileName)
        Files.copy(file.inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING)

        return storedFileName
    }

    fun deleteFile(fileName: String) {
        try {
            val filePath = Paths.get(uploadDir).resolve(fileName)
            Files.deleteIfExists(filePath)
        } catch (e: Exception) {
            // 파일 삭제 실패는 무시 (로그만)
        }
    }
}
