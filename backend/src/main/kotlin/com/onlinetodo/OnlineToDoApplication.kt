package com.onlinetodo

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class OnlineToDoApplication

fun main(args: Array<String>) {
    runApplication<OnlineToDoApplication>(*args)
}
