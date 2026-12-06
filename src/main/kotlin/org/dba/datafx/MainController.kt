package org.dba.datafx

import com.mongodb.client.model.*
import com.mongodb.client.model.Filters.eq
import javafx.application.Platform
import javafx.collections.FXCollections
import javafx.fxml.FXML
import javafx.scene.control.*
import javafx.scene.control.cell.PropertyValueFactory
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.javafx.JavaFx
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import org.bson.BsonType
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.*


class MainController {


    @FXML
    lateinit var productYearTextField: TextField

    @FXML
    lateinit var productButton: Button

    @FXML
    lateinit var productComboBox: ComboBox<String>

    @FXML
    lateinit var ucidProductColumn: TableColumn<ProductOpportunity, String>

    @FXML
    lateinit var customerColumn: TableColumn<ProductOpportunity, String>

    @FXML
    lateinit var opportunityColumn: TableColumn<ProductOpportunity, String>

    @FXML
    lateinit var productDateColumn: TableColumn<ProductOpportunity, String>

    @FXML
    lateinit var opportunityTableView: TableView<ProductOpportunity>

    @FXML
    lateinit var tabProduct: Tab

    @FXML
    lateinit var monthComboBox: ComboBox<String>

    @FXML
    lateinit var fileColumn: TableColumn<UcidDetails, String>

    @FXML
    lateinit var exportDateColumn: TableColumn<UcidDetails, String>

    @FXML
    lateinit var ucidColumn: TableColumn<UcidDetails, String>

    @FXML
    lateinit var productColumn: TableColumn<ProductCount, String>

    @FXML
    lateinit var countColumn: TableColumn<ProductCount, Int>

    @FXML
    lateinit var ucidTableView: TableView<UcidDetails>

    @FXML
    lateinit var productTableView: TableView<ProductCount>

    @FXML
    lateinit var reportButton: Button

    @FXML
    lateinit var buttonDelete: Button

    @FXML
    lateinit var buttonStore: Button

    @FXML
    lateinit var buttonQuit: Button

    @FXML
    lateinit var buttonLoad: Button

    @FXML
    lateinit var buttonDetete: Button

    @FXML
    lateinit var opeSearchButton: Button


    @FXML
    lateinit var yearGroup: ToggleGroup

    @FXML
    lateinit var radio2024: RadioButton

    @FXML
    lateinit var radio2026: RadioButton

    @FXML
    lateinit var radio2025: RadioButton

    @FXML
    lateinit var yearTextField: TextField

    @FXML
    lateinit var opeTextField: TextField

    @FXML
    lateinit var textFieldDate: TextField

    @FXML
    lateinit var textFieldProduct: TextField

    @FXML
    lateinit var textFieldFileName: TextField

    @FXML
    lateinit var textFieldOPE: TextField

    @FXML
    lateinit var textFieldCustomer: TextField

    @FXML
    lateinit var textFieldUCID: TextField

    @FXML
    lateinit var textAreaResult: TextArea

    @FXML
    lateinit var tabPane: TabPane

    @FXML
    lateinit var tabMain: Tab

    @FXML
    lateinit var tabOpportunity: Tab

    @FXML
    lateinit var tabSummary: Tab

    @FXML
    lateinit var labelJavaFX: Label

    @FXML
    lateinit var labelJDK: Label


    private val controllerScope = CoroutineScope(Dispatchers.JavaFx + SupervisorJob())

    var ucidFileName: String = ""
    var ucidDirName: String = ""
    var currentYear: String = "2026"
    val archiveRootPath = "C:\\Users\\albertd\\OneDrive - Hewlett Packard Enterprise\\HPE\\Configs\\"
    var archiveYearPath = archiveRootPath + currentYear
    val downloadPath: Path = Paths.get("C:\\Users\\albertd\\Downloads")

    var products: List<String> = emptyList()

    companion object {
        val logger: Logger = LoggerFactory.getLogger("dataFX")
    }

    @FXML
    fun initialize() {

        MongoManage.select(currentYear)

        labelJDK.text = "Java SDK version: ${Runtime.version()}"
        labelJavaFX.text = "JavaFX version: ${System.getProperty("javafx.runtime.version")}"

        ucidColumn.cellValueFactory = PropertyValueFactory("ucid")
        exportDateColumn.cellValueFactory = PropertyValueFactory("exportDate")
        fileColumn.cellValueFactory = PropertyValueFactory("fileName")

        productColumn.cellValueFactory = PropertyValueFactory("product")
        countColumn.cellValueFactory = PropertyValueFactory("count")

        opportunityColumn.cellValueFactory = PropertyValueFactory("ope")
        customerColumn.cellValueFactory = PropertyValueFactory("customer")
        ucidProductColumn.cellValueFactory = PropertyValueFactory("ucid")
        productDateColumn.cellValueFactory = PropertyValueFactory("exportDate")


        val months = Month.entries.map { it.getDisplayName(TextStyle.FULL, Locale.ENGLISH) }
        monthComboBox.items = FXCollections.observableArrayList(months)
        yearTextField.text = LocalDate.now().year.toString()
        productYearTextField.text = LocalDate.now().year.toString()

        loadProducts()
    }

    @FXML
    fun yearSelect() {
        val selectedToggle = yearGroup.selectedToggle
        var selectedYear = ""
        if (selectedToggle != null) {
            val selectedRadio = selectedToggle as RadioButton
            selectedYear = selectedRadio.text
        }
        if (selectedYear != currentYear) {
            currentYear = selectedYear


            MongoManage.select(selectedYear)
            archiveYearPath = archiveRootPath + currentYear

            controllerScope.launch {
                val count = withContext(Dispatchers.IO) {
                    MongoManage.collection.countDocuments()

                }
                textAreaResult.text = "Year $currentYear selected count: $count"
            }
        }

    }

    @FXML
    fun loadUCID() {
        val ucidToFind = textFieldUCID.text.trim()
        if (ucidToFind.isBlank()) {
            textAreaResult.text = "Please enter a UCID to load."
            return
        }

        buttonLoad.isDisable = true
        textAreaResult.text = "Loading UCID: $ucidToFind..."

        controllerScope.launch {
            try {
                val config = withContext(Dispatchers.IO) {
                    MongoManage.collection
                        .find(eq("ucid", ucidToFind))
                        .firstOrNull()
                }
                if (config != null) {
                    textFieldOPE.text = config.ope
                    textFieldProduct.text = config.product
                    textFieldFileName.text = config.fileName
                    textFieldCustomer.text = config.customer
                    textFieldDate.text = config.exportDate

                    val configFile = File(config.fileName)

                    ucidDirName = configFile.parent ?: ""
                    ucidFileName = configFile.name

                    textAreaResult.text = "Successfully loaded data for customer: ${config.customer}"

                } else {
                    clearLoadedUCIDFields()

                    ucidDirName = ""
                    ucidFileName = ""

                    textAreaResult.text = "No data found for UCID: $ucidToFind"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ucidDirName = ""
                ucidFileName = ""

                clearLoadedUCIDFields()
                logger.error(
                    "Error loading UCID: $ucidToFind",e)

                textAreaResult.text =
                    "Error loading UCID: $ucidToFind\n${e.message}"

            } finally {
                buttonLoad.isDisable = false
            }
        }
    }

    private fun clearLoadedUCIDFields() {
        textFieldOPE.clear()
        textFieldProduct.clear()
        textFieldFileName.clear()
        textFieldCustomer.clear()
        textFieldDate.clear()
    }

    @FXML
    fun deleteUCID() {
        val ucidToDelete = textFieldUCID.text.trim()

        if (ucidToDelete.isBlank()) {
            textAreaResult.text = "Please enter a UCID to delete."
            return
        }

        buttonDelete.isDisable = true

        controllerScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {

                    // Find record first so we know which archive file belongs to it
                    val config = MongoManage.collection
                        .find(eq("ucid", ucidToDelete))
                        .firstOrNull()

                    if (config == null) {
                        return@withContext DeleteResult.NotFound
                    }

                    val fileName = config.fileName

                    // Delete database record FIRST
                    val dbResult = MongoManage.collection
                        .deleteOne(eq("ucid", ucidToDelete))

                    // Do NOT touch archive if database deletion failed
                    if (dbResult.deletedCount != 1L) {
                        return@withContext DeleteResult.DatabaseDeleteFailed
                    }

                    // Database deletion succeeded, now delete archive file
                    val fileDeleted = deleteFileFromArchive(
                        fileName = fileName,
                        dirName = archiveYearPath
                    )

                    if (fileDeleted) {
                        DeleteResult.Success
                    } else {
                        DeleteResult.ArchiveDeleteFailed(fileName)
                    }
                }

                // JavaFX thread
                when (result) {

                    DeleteResult.Success -> {
                        textAreaResult.text =
                            "Successfully deleted UCID: $ucidToDelete"

                        textFieldUCID.clear()
                    }

                    DeleteResult.NotFound -> {
                        textAreaResult.text =
                            "No data found for UCID: $ucidToDelete"
                    }

                    DeleteResult.DatabaseDeleteFailed -> {
                        textAreaResult.text =
                            "Unable to delete database record for UCID: $ucidToDelete.\n" +
                                    "The archive file was NOT deleted."
                    }

                    is DeleteResult.ArchiveDeleteFailed -> {
                        textAreaResult.text =
                            "Database record for UCID $ucidToDelete was deleted, " +
                                    "but the archive file could not be deleted:\n" +
                                    result.fileName
                    }
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {

                logger.error(
                    "Error deleting UCID: $ucidToDelete",e)

                textAreaResult.text =
                    "Error deleting UCID: $ucidToDelete\n${e.message}"

            } finally {
                buttonDelete.isDisable = false
            }
        }
    }


    private fun deleteFileFromArchive(
        fileName: String,
        dirName: String
    ): Boolean {
        return try {

            val filePath = Paths.get(dirName, fileName)

            Files.deleteIfExists(filePath)

        } catch (e: IOException) {

            logger.error(
                "Failed to delete archive file: $fileName",e)

            false
        }
    }


    private sealed class DeleteResult {

        data object Success : DeleteResult()

        data object NotFound : DeleteResult()

        data object DatabaseDeleteFailed : DeleteResult()

        data class ArchiveDeleteFailed(
            val fileName: String
        ) : DeleteResult()
    }

    @FXML
    fun storeConfigData() {
        buttonStore.isDisable = true
        textAreaResult.text = "Starting to process files...\n"

        controllerScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    processExcelFiles()
                }
                textAreaResult.appendText("Finished processing all files.\n")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.error("A critical error occurred during file processing.", e)
                textAreaResult.appendText("ERROR: An unexpected error occurred. Check logs.\n")
            } finally {
                buttonStore.isDisable = false
            }
        }
    }


    private suspend fun processExcelFiles() {

        products = loadProductList()

        withContext(Dispatchers.JavaFx) {
            productComboBox.items.setAll(products)
        }

        if (!Files.isDirectory(downloadPath)) {
            logger.error("Downloads directory not found: $downloadPath")

            withContext(Dispatchers.JavaFx) {
                textAreaResult.appendText("ERROR: Downloads directory not found.\n") }
            return
        }

        val excelFiles = findExcelFiles(downloadPath)
        withContext(Dispatchers.JavaFx) {
            textAreaResult.appendText("Found ${excelFiles.size} Excel files to process.\n") }

        for (filePath in excelFiles) {
            currentCoroutineContext().ensureActive()
            try {
                val result = parseConfigFromFile(filePath)

                if (result == null) {
                    logger.warn("File ${filePath.fileName} is not a valid config file.")
                    withContext(Dispatchers.JavaFx) {
                        textAreaResult.appendText("Skipped invalid config file: ${filePath.fileName}\n")
                    }
                    continue
                }

                val (newConfig, dirName) = result

                MongoManage.collection.insertOne(newConfig)
                logger.info("Successfully inserted config from: ${newConfig.fileName}")

                moveFileToArchive(filePath, dirName)

                logger.info(
                    "Successfully archived file: $filePath"
                )

                withContext(Dispatchers.JavaFx) {
                    textAreaResult.appendText("Processed and archived: ${filePath.fileName}\n")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.error("Failed to process file $filePath", e)
                withContext(Dispatchers.JavaFx) {
                    textAreaResult.appendText("ERROR processing file: ${filePath.fileName}. See logs.\n")
                }
            }
        }
    }

    private fun loadProductList(): List<String> {
        val fileName = "/productList.txt"
        return try {
            val inputStream = MainController::class.java.getResourceAsStream(fileName)
                ?: throw IOException("Resource not found: $fileName")
            inputStream.bufferedReader().use { it.readLines() }

        } catch (e: IOException) {
            logger.error("Failed to load search list from file $fileName", e)
            return emptyList()
        }
    }

    private fun loadProducts() {
        controllerScope.launch {
            products = withContext(Dispatchers.IO) {
                MongoManage.collection.distinct<String>("product", Filters.ne("product", null)).toList().sorted()
            }
            productComboBox.items.setAll(products)
            productComboBox.selectionModel.selectFirst()
        }

    }


    private fun findExcelFiles(directoryPath: Path): List<Path> {
        return try {
            Files.walk(directoryPath, 1)
                .filter {
                    Files.isRegularFile(it) && (it.toString().endsWith(".xlsx"))
                }
                .toList()
        } catch (e: IOException) {
            logger.error("Error walking directory $directoryPath", e)
            emptyList()
        }
    }

    private fun moveFileToArchive(sourcePath: Path, dirName: String) {
        try {
            val archiveDir = Paths.get(archiveYearPath, dirName)
            Files.createDirectories(archiveDir)
            val destinationPath = archiveDir.resolve(sourcePath.fileName)
            Files.move(sourcePath, destinationPath, StandardCopyOption.REPLACE_EXISTING)
        } catch (e: IOException) {
            logger.error("Failed to archive file: $sourcePath", e)
        }
    }

    private fun parseConfigFromFile(filePath: Path): Pair<Config, String>? {
        try {
            FileInputStream(filePath.toFile()).use { fis ->
                XSSFWorkbook(fis).use { workbook ->
                    val sheet = workbook.getSheetAt(0)
                    val firstCell = sheet.getRow(0)?.getCell(0)

                    // Guard Clause: Exit early if not a valid config file
                    if (firstCell?.cellType != CellType.STRING || !firstCell.stringCellValue.startsWith("Config")) {
                        return null
                    }

                    val headerWords = firstCell.stringCellValue.split(" ")
                    val product = headerWords.getOrNull(3) ?: "Unknown"
                    val dirName = headerWords.getOrNull(2) ?: "Misc"

                    // Using safe calls (?.) and elvis operators (?:) to prevent NullPointerExceptions
                    val ucid = sheet.getRow(1)?.getCell(0)?.stringCellValue?.split(" ")?.getOrNull(1) ?: ""
                    val exportDate = sheet.getRow(2)?.getCell(0)?.stringCellValue?.split(" ")?.getOrNull(2) ?: ""
                    val ope = sheet.getRow(3)?.getCell(0)?.stringCellValue?.substringAfter(": ") ?: ""
                    val customer = sheet.getRow(4)?.getCell(0)?.stringCellValue?.substringAfter(": ") ?: ""
                    val fileName = dirName + "\\" + filePath.fileName.toString()

                    val archiveDir = Paths.get(archiveYearPath, dirName)
                    val isUnique = if (Files.isDirectory(archiveDir)) "0" else "1"

                    if (!products.contains(product)) {
                        logger.error("Invalid product $product in $fileName")
                        return null
                    }

                    // Return a new, immutable Config object
                    val config = Config(
                        product = product, ucid = ucid, exportDate = exportDate, ope = ope,
                        customer = customer, fileName = fileName, unique = isUnique
                    )
                    return config to dirName
                }
            }
        } catch (e: IOException) {
            logger.error("Could not read or parse Excel file: $filePath", e)
            return null
        }
    }

    @FXML
    fun searchByOpe() {
        val opeToFind = opeTextField.text

        if (opeToFind.isNullOrBlank()) {
            ucidTableView.placeholder = Label("Please enter an OPE to search")
            return
        }

        opeSearchButton.isDisable = true
        ucidTableView.items.clear()
        ucidTableView.placeholder = Label("Loading details for OPE: $opeToFind...")

        controllerScope.launch {
            try {
                val results = withContext(Dispatchers.IO) {
                    fetchUcidDetailsForOpe(opeToFind)
                }
                ucidTableView.items = FXCollections.observableArrayList(results)
                if (results.isEmpty()) {
                    ucidTableView.placeholder = Label("No data found for OPE: $opeToFind.")
                }
            } catch (e: Exception) {
                if (e is CancellationException) {
                    ensureActive()
                }
                logger.error("Failed to fetch details for OPE: $opeToFind", e)
                ucidTableView.placeholder = Label("Error loading details. See logs for details.")
            } finally {
                opeSearchButton.isDisable = false
            }
        }

    }

    private suspend fun fetchUcidDetailsForOpe(ope: String): List<UcidDetails> {
        val mongoResults = MongoManage.collection
            .withDocumentClass<UcidDetails>()
            .find(eq("ope", ope))
            .projection(
                Projections.fields(
                    Projections.include("ucid", "exportDate", "fileName"),
                    Projections.excludeId()
                )
            )
            .toList()
        return mongoResults.map { result ->
            UcidDetails(result.ucid, result.exportDate, result.fileName)
        }.sortedByDescending { it.exportDate }
    }

    @FXML
    fun generateProductReport() {
        val selectedMonthName = monthComboBox.value

        if (selectedMonthName.isNullOrBlank()) {
            productTableView.placeholder = Label("Please select a month and enter a year")
            return
        }

        reportButton.isDisable = true
        productTableView.items.clear()
        productTableView.placeholder = Label("Loading report...")

        controllerScope.launch {
            try {
                val results = withContext(Dispatchers.IO) {
                    fetchProductCounts(selectedMonthName, currentYear)
                }

                productTableView.items = FXCollections.observableArrayList(results)
                if (results.isEmpty()) {
                    productTableView.placeholder = Label("No data found for the selected period.")
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.error("Failed to generate product report", e)
                productTableView.placeholder = Label("Error loading report. See logs for details.")
            } finally {
                // Re-enable the button
                reportButton.isDisable = false
            }
        }
    }

    suspend fun fetchProductCounts(monthName: String, year: String): List<ProductCount> {

        val monthNumber = Month.entries.first { it.getDisplayName(TextStyle.FULL, Locale.ENGLISH) == monthName }.value
        val monthString = monthNumber.toString().padStart(2, '0')

        // Create a regex to match dates like "YYYY-MM-DD"
        val dateRegex = "^$year-$monthString-.*"

        // Define the aggregation pipeline
        val pipeline = listOf(
            // Stage 1: Find documents that match the date AND have a non-null product field.
            Aggregates.match(
                Filters.and(
                    Filters.regex("exportDate", dateRegex),
                    Filters.type("product", BsonType.STRING),
                )
            ),
            // Stage 2: Group by the 'product' field and count the items in each group
            Aggregates.group("\$product", Accumulators.sum("count", 1)),
            // Stage 3: Reshape the output to be more friendly
            Aggregates.project(
                Projections.fields(
                    Projections.computed("product", $$"$_id"),
                    Projections.include("count"),
                    Projections.excludeId()
                )
            )
        )

        // Execute the pipeline and map the results to our UI data class
        return MongoManage.collection
            .aggregate<AggregationResult>(pipeline)
            .toList()
            .filter { it.product != null }
            .map { ProductCount(it.product!!, it.count) } // Map to the TableView's data class
            .sortedByDescending { it.count } // Sort for better presentation
    }

    @FXML
    fun generateOpportunityReport() {
        val selectedProduct = productComboBox.value

        if (selectedProduct.isNullOrBlank()) {
            opportunityTableView.placeholder = Label("Select a product.")
            return
        }

        productButton.isDisable = true
        opportunityTableView.items.clear()
        opportunityTableView.placeholder = Label("Loading report...")

        controllerScope.launch {
            try {
                val results: List<ProductOpportunity> =
                    withContext(Dispatchers.IO) {
                        fetchRecentUcidInfo(selectedProduct)

                    }

                opportunityTableView.items.setAll(results)

                opportunityTableView.placeholder =
                    Label(
                        if (results.isEmpty()) {
                            "No opportunities found."
                        } else {
                            ""
                        }
                    )

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.error("Failed to generate product report", e)
                opportunityTableView.placeholder = Label("Error loading report. See logs for details.")
            } finally {
                // Re-enable the button
                productButton.isDisable = false
            }
        }

    }

    private suspend fun fetchRecentUcidInfo(product: String): List<ProductOpportunity> {
        val pipeline = listOf(
            Aggregates.match(eq("product", product)),

            Aggregates.sort(Sorts.descending("exportDate")),

            Aggregates.group(
                "\$ope",
                Accumulators.first("ope", "\$ope"),
                Accumulators.first("ucid", "\$ucid"),
                Accumulators.first("customer", "\$customer"),
                Accumulators.first("exportDate", "\$exportDate")
            ),
            Aggregates.project(
                Projections.fields(
                    Projections.include("ope", "ucid", "customer", "exportDate"),
                    Projections.excludeId()

                )
            ),

            Aggregates.sort(
                Sorts.descending("exportDate")
            )
        )
        return MongoManage.collection
            .withDocumentClass<ProductOpportunity>()
            .aggregate(pipeline)
            .toList()
    }

    @FXML
    fun quit() {
        Platform.exit()

    }


}