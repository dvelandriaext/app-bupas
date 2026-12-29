package co.com.coexito.bupas.core.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import co.com.coexito.bupas.core.security.DatabaseKeyProvider
import co.com.coexito.bupas.data.local.BupasDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import java.nio.charset.StandardCharsets
import javax.inject.Singleton
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private val SQLITE_PLAINTEXT_HEADER = "SQLite format 3".toByteArray(StandardCharsets.US_ASCII)

    @Provides
    @Singleton
    fun provideBupasDatabase(
        @ApplicationContext context: Context,
        databaseKeyProvider: DatabaseKeyProvider
    ): BupasDatabase {
        System.loadLibrary("sqlcipher")
        deleteLegacyPlaintextDatabaseIfPresent(context.getDatabasePath(BupasDatabase.DATABASE_NAME))
        val passphrase = databaseKeyProvider.getOrCreateDatabasePassphrase()
        return try {
            Room.databaseBuilder(
                context,
                BupasDatabase::class.java,
                BupasDatabase.DATABASE_NAME
            )
                .openHelperFactory(SupportOpenHelperFactory(passphrase))
                .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
                .addMigrations(*BupasDatabase.MIGRATIONS)
                .build()
        } finally {
            passphrase.fill(0)
        }
    }

    private fun deleteLegacyPlaintextDatabaseIfPresent(dbFile: File) {
        if (!dbFile.exists() || dbFile.length() < SQLITE_PLAINTEXT_HEADER.size) return
        val header = ByteArray(SQLITE_PLAINTEXT_HEADER.size)
        val bytesRead = runCatching {
            dbFile.inputStream().use { it.read(header) }
        }.getOrDefault(0)
        if (bytesRead == SQLITE_PLAINTEXT_HEADER.size && header.contentEquals(SQLITE_PLAINTEXT_HEADER)) {
            dbFile.delete()
            File("${dbFile.absolutePath}-wal").delete()
            File("${dbFile.absolutePath}-shm").delete()
        }
    }
}
