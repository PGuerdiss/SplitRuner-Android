package com.example.splitruner

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// ATUALIZAÇÃO: Adiciona Run::class e incrementa a versão para 2
@Database(entities = [Milestone::class, Run::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun milestoneDao(): MilestoneDao
    abstract fun runDao(): RunDao // Adiciona o novo DAO

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "splitruner_database"
                )
                    // ATUALIZAÇÃO: Como mudamos a estrutura, precisamos dizer ao Room como migrar.
                    // Esta opção apaga o banco de dados antigo e cria um novo.
                    // Seus marcos de teste serão apagados, o que é normal durante o desenvolvimento.
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}