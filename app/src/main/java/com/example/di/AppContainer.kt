package com.example.di

import android.content.Context
import com.example.data.local.JappaleDatabase
import com.example.data.local.SessionPreferences
import com.example.data.repository.AssociationDataRepository
import com.example.data.repository.AuthRepository
import com.example.data.service.CsvReportExporter
import com.example.data.service.LocalNotificationHelper
import com.example.data.service.MediaStorageHelper
import com.example.data.service.NetworkStatusMonitor
import com.example.data.service.PdfReceiptGenerator

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: JappaleDatabase = JappaleDatabase.getInstance(appContext)
    val preferences: SessionPreferences = SessionPreferences(appContext)
    val notificationHelper: LocalNotificationHelper = LocalNotificationHelper(appContext)
    val pdfReceiptGenerator: PdfReceiptGenerator = PdfReceiptGenerator(appContext)
    val csvReportExporter: CsvReportExporter = CsvReportExporter(appContext)
    val networkStatusMonitor: NetworkStatusMonitor = NetworkStatusMonitor(appContext)
    val mediaStorageHelper: MediaStorageHelper = MediaStorageHelper(appContext)

    val authRepository: AuthRepository = AuthRepository(
        database = database,
        preferences = preferences
    )

    val dataRepository: AssociationDataRepository = AssociationDataRepository(
        database = database,
        notificationHelper = notificationHelper,
        pdfGenerator = pdfReceiptGenerator
    )
}
