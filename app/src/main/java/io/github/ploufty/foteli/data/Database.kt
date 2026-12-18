package io.github.ploufty.foteli.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/**
 * Réglages et sécurité (docs/v0/donnees.md § 1 C).
 * Le PIN et le code de secours ne sont jamais stockés en clair : seulement leur empreinte.
 */
@Entity(tableName = "settings")
data class Settings(
    @PrimaryKey val id: Int = 1,
    val className: String = "",
    val pinHash: String = "",
    val rescueHash: String = "",
    val failedPinAttempts: Int = 0,
    val pinLockedUntil: Long = 0,
    val autoCloseTeacher: Boolean = true,
    val setupDone: Boolean = false,
    /** Mode libre « Souvenirs » : désactivé tant que l'enseignant ne l'active pas. */
    @ColumnInfo(defaultValue = "0") val freeMode: Boolean = false,
    @ColumnInfo(defaultValue = "0") val freeModeFrontCamera: Boolean = false,
    /** Période en cours : 0 = automatique (d'après la date), 1 à 5 = choisie ([Periods]). */
    @ColumnInfo(defaultValue = "0") val period: Int = 0,
)

/** Représentation de l'élève sur l'accueil. */
enum class StudentLook { ROBOT, NAME, PHOTO }

/** Donnée personnelle minimale : prénom et représentation (docs/v0/donnees.md § 1 B). */
@Entity(tableName = "students")
data class Student(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val firstName: String,
    val look: StudentLook,
    val robot: Int,
    val createdAt: Long = System.currentTimeMillis(),
    /** Photo de l'élève (nom du fichier dans le dossier privé des visages), si [look] = PHOTO. */
    val photo: String? = null,
)

/**
 * Atelier (donnée pédagogique, sans donnée d'élève) : docs/v0/donnees.md § 1 A.
 * [image] : une illustration intégrée, ou la photo du modèle (voir [ImageKeys]).
 */
@Entity(tableName = "workshops")
data class Workshop(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val image: String,
    val competencies: List<String>,
    val frontCamera: Boolean = false,
    val active: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    /** Atelier terminé : rangé à part, jamais actif, ses photos restent. */
    @ColumnInfo(defaultValue = "0") val archived: Boolean = false,
    /** Modèle d'atelier : jamais montré aux enfants, sert à créer des ateliers (année suivante, variantes). */
    @ColumnInfo(defaultValue = "0") val template: Boolean = false,
)

/**
 * Trace : une photo validée par un enfant (docs/v0/donnees.md § 1 B).
 * [workshopId] = null : photo libre, rangée dans Souvenirs.
 */
@Entity(tableName = "traces")
data class Trace(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val workshopId: Long?,
    /** Nom du fichier dans le dossier privé des photos. */
    val file: String,
    /** Copie des compétences au moment de la photo : modifier l'atelier ne réécrit pas l'historique (Q4). */
    val competencies: List<String>,
    val takenAt: Long = System.currentTimeMillis(),
    /** Période scolaire de la photo (1 à 5, [Periods]). */
    @ColumnInfo(defaultValue = "0") val period: Int = 0,
)

class Converters {
    @TypeConverter
    fun fromList(list: List<String>): String = list.joinToString(",")

    @TypeConverter
    fun toList(text: String): List<String> = text.split(",").filter { it.isNotBlank() }
}

@Dao
interface FoteliDao {
    @Query("SELECT * FROM settings WHERE id = 1")
    fun settings(): Flow<Settings?>

    @Query("SELECT * FROM settings WHERE id = 1")
    suspend fun settingsNow(): Settings?

    @Upsert
    suspend fun saveSettings(settings: Settings)

    @Query("SELECT * FROM students")
    fun students(): Flow<List<Student>>

    @Query("SELECT * FROM students")
    suspend fun studentsNow(): List<Student>

    @Insert
    suspend fun insertStudents(students: List<Student>)

    @Update
    suspend fun updateStudent(student: Student)

    @Query("DELETE FROM students WHERE id = :id")
    suspend fun deleteStudent(id: Long)

    @Query("DELETE FROM students")
    suspend fun deleteAllStudents()

    @Query("SELECT * FROM workshops WHERE template = 0 ORDER BY createdAt")
    fun workshops(): Flow<List<Workshop>>

    @Query("SELECT * FROM workshops WHERE template = 1 ORDER BY title")
    fun templates(): Flow<List<Workshop>>

    @Query("UPDATE workshops SET archived = :archived, active = 0 WHERE id = :id")
    suspend fun setWorkshopArchived(id: Long, archived: Boolean)

    /** Tous les ateliers, modèles compris (sauvegarde). */
    @Query("SELECT * FROM workshops ORDER BY createdAt")
    suspend fun workshopsNow(): List<Workshop>

    @Insert
    suspend fun insertWorkshop(workshop: Workshop): Long

    @Update
    suspend fun updateWorkshop(workshop: Workshop)

    @Query("UPDATE workshops SET active = :active WHERE id = :id")
    suspend fun setWorkshopActive(id: Long, active: Boolean)

    @Query("UPDATE workshops SET active = 0")
    suspend fun deactivateAllWorkshops()

    @Query("DELETE FROM workshops WHERE id = :id")
    suspend fun deleteWorkshop(id: Long)

    @Query("DELETE FROM workshops")
    suspend fun deleteAllWorkshops()

    @Query("SELECT * FROM traces ORDER BY takenAt DESC")
    fun traces(): Flow<List<Trace>>

    @Insert
    suspend fun insertTrace(trace: Trace): Long

    @Query("SELECT * FROM traces ORDER BY takenAt DESC")
    suspend fun tracesNow(): List<Trace>

    @Insert
    suspend fun insertWorkshops(workshops: List<Workshop>)

    @Insert
    suspend fun insertTraces(traces: List<Trace>)

    @Query("DELETE FROM traces WHERE id = :id")
    suspend fun deleteTrace(id: Long)

    @Query("SELECT file FROM traces WHERE studentId = :studentId")
    suspend fun traceFilesOfStudent(studentId: Long): List<String>

    @Query("SELECT file FROM traces WHERE workshopId = :workshopId")
    suspend fun traceFilesOfWorkshop(workshopId: Long): List<String>

    @Query("DELETE FROM traces WHERE studentId = :studentId")
    suspend fun deleteTracesOfStudent(studentId: Long)

    @Query("DELETE FROM traces WHERE workshopId = :workshopId")
    suspend fun deleteTracesOfWorkshop(workshopId: Long)

    @Query("DELETE FROM traces")
    suspend fun deleteAllTraces()

    @Query("SELECT file FROM traces WHERE takenAt < :before")
    suspend fun traceFilesBefore(before: Long): List<String>

    @Query("DELETE FROM traces WHERE takenAt < :before")
    suspend fun deleteTracesBefore(before: Long)
}

/** 0.2 → 0.3 : ajout des ateliers et du mode libre, sans toucher à la classe existante. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE settings ADD COLUMN freeMode INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE settings ADD COLUMN freeModeFrontCamera INTEGER NOT NULL DEFAULT 0")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS workshops (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, image TEXT NOT NULL, " +
                "competencies TEXT NOT NULL, frontCamera INTEGER NOT NULL, active INTEGER NOT NULL, createdAt INTEGER NOT NULL)",
        )
    }
}

/** 0.3 → 0.4 : ajout des traces (photos validées). */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS traces (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, studentId INTEGER NOT NULL, workshopId INTEGER, " +
                "file TEXT NOT NULL, competencies TEXT NOT NULL, takenAt INTEGER NOT NULL)",
        )
    }
}

/** 0.6 → 0.7 : photo de l'élève. */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE students ADD COLUMN photo TEXT")
    }
}

/** 0.10 → 0.11 : ateliers archivés, modèles d'ateliers, périodes P1 à P5. */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE workshops ADD COLUMN archived INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE workshops ADD COLUMN template INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE settings ADD COLUMN period INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE traces ADD COLUMN period INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE traces SET period = ${Periods.SQL_FROM_TAKEN_AT}")
    }
}

// Les évolutions du schéma se feront par migrations écrites à la main :
// aucune donnée ne doit être perdue lors d'une mise à jour.
@Database(entities = [Settings::class, Student::class, Workshop::class, Trace::class], version = 5, exportSchema = false)
@TypeConverters(Converters::class)
abstract class FoteliDatabase : RoomDatabase() {
    abstract fun dao(): FoteliDao

    companion object {
        @Volatile
        private var instance: FoteliDatabase? = null

        fun get(context: Context): FoteliDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, FoteliDatabase::class.java, "foteli.db")
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }
    }
}
