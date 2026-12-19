package com.example.liftassistant.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider

/** An in-memory database built the same way as the app's, seeding and foreign keys included. */
fun inMemoryDatabase(): LiftAssistantDatabase =
    Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        LiftAssistantDatabase::class.java
    )
        .addCallback(LiftAssistantDatabase.CALLBACK)
        .allowMainThreadQueries()
        .build()
