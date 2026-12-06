package org.dba.datafx

import com.mongodb.kotlin.client.coroutine.MongoClient
import com.mongodb.kotlin.client.coroutine.MongoCollection
import com.mongodb.kotlin.client.coroutine.MongoDatabase
import org.slf4j.LoggerFactory

object MongoManage {
    private var client: MongoClient? = null

    private const val CONNECTION_STRING = "mongodb://localhost:27017"
    private const val DATABASE_NAME = "HPC-AI"
    private var database: MongoDatabase? = null


    private val logger = LoggerFactory.getLogger(MongoManage::class.java)

    fun connect(): Boolean {
        if (client != null && database != null) {
            return true
        }
        return try {
            logger.info("Connecting to MongoDB at ${CONNECTION_STRING}...")

            client = MongoClient.create(CONNECTION_STRING)
            database = client?.getDatabase(DATABASE_NAME)
            true

        } catch (e: Exception) {
            logger.error("Failed to connect to MongoDB: ${e.message}")
            client = null
            database = null
            false
        }
    }

    fun select(year: String): MongoCollection<Config> {
        require(year.isNotBlank()) {
            "MongoDB collection year cannot be blank."
        }
        if (database == null) {
            logger.info(
                "MongoDB not initialized. Connecting before selecting collection."
            )
            if (!connect()) {
                throw IllegalStateException(
                    "Unable to connect to MongoDB."
                )
            }
        }
        val db = database
            ?: throw IllegalStateException(
                "MongoDB database $DATABASE_NAME is unavailable."
            )

        val collectionName = "configs$year"

        logger.info(
            "Selecting MongoDB collection: $collectionName"
        )

        return db.getCollection<Config>(collectionName)
    }

    fun disconnect() {
        try {
            client?.close()
            logger.info(
                "MongoDB connection closed."
            )
        } catch (e: Exception) {
            logger.error(
                "Error closing MongoDB connection",e)

        } finally {

            database = null
            client = null
        }
    }
}


