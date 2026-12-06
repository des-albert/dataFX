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
    lateinit var ucidProductColumn:
            TableColumn<ProductOpportunity, String>

    @FXML
    lateinit var customerColumn:
            TableColumn<ProductOpportunity, String>

    @FXML
    lateinit var opportunityColumn:
            TableColumn<ProductOpportunity, String>

    @FXML
    lateinit var productDateColumn:
            TableColumn<ProductOpportunity, String>

    @FXML
    lateinit var opportunityTableView:
            TableView<ProductOpportunity>

    @FXML
    lateinit var tabProduct: Tab

    @FXML
    lateinit var monthComboBox: ComboBox<String>

    @FXML
    lateinit var fileColumn:
            TableColumn<UcidDetails, String>

    @FXML
    lateinit var exportDateColumn:
            TableColumn<UcidDetails, String>

    @FXML
    lateinit var ucidColumn:
            TableColumn<UcidDetails, String>

    @FXML
    lateinit var productColumn:
            TableColumn<ProductCount, String>

    @FXML
    lateinit var countColumn:
            TableColumn<ProductCount, Int>

    @FXML
    lateinit var ucidTableView:
            TableView<UcidDetails>

    @FXML
    lateinit var productTableView:
            TableView<ProductCount>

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
    lateinit var opeSearchButton: Button

    @FXML
    lateinit var yearGroup: ToggleGroup

    @FXML
    lateinit var radio2024: RadioButton

    @FXML
    lateinit var radio2025: RadioButton

    @FXML
    lateinit var radio2026: RadioButton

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

    private var ucidFileName: String = ""
    private var ucidDirName: String = ""
    private var currentYear: String = "2026"

    private val archiveRootPath =
        "C:\\Users\\albertd\\OneDrive - Hewlett Packard Enterprise\\HPE\\Configs\\"

    private var archiveYearPath = archiveRootPath + currentYear
    private val downloadPath: Path = Paths.get("C:\\Users\\albertd\\Downloads")
    private var products: List<String> = emptyList()

    companion object {
        val logger: Logger =
            LoggerFactory.getLogger("dataFX")
    }

    @FXML
    fun initialize() {
        labelJDK.text = "Java SDK version: ${Runtime.version()}"
        labelJavaFX.text = "JavaFX version: ${System.getProperty("javafx.runtime.version")}"

        configureTableColumns()
        configureMonthList()

        val currentCalendarYear = LocalDate.now().year.toString()
        yearTextField.text = currentCalendarYear
        productYearTextField.text = currentCalendarYear

        selectInitialYearRadioButton()
        initializeMongoDB()
    }

    private fun configureTableColumns() {
        ucidColumn.cellValueFactory = PropertyValueFactory("ucid")
        exportDateColumn.cellValueFactory = PropertyValueFactory("exportDate")
        fileColumn.cellValueFactory = PropertyValueFactory("fileName")
        productColumn.cellValueFactory = PropertyValueFactory("product")
        countColumn.cellValueFactory = PropertyValueFactory("count")
        opportunityColumn.cellValueFactory = PropertyValueFactory("ope")
        customerColumn.cellValueFactory = PropertyValueFactory("customer")
        ucidProductColumn.cellValueFactory = PropertyValueFactory("ucid")
        productDateColumn.cellValueFactory = PropertyValueFactory("exportDate")
    }

    private fun configureMonthList() {

        val months = Month.entries.map {
            it.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
        }
        monthComboBox.items = FXCollections.observableArrayList(months)

        val currentMonthName = LocalDate.now().month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
        monthComboBox.selectionModel.select(currentMonthName)
    }

    private fun selectInitialYearRadioButton() {

        val initialRadio =
            listOf(
                radio2024,
                radio2025,
                radio2026
            ).firstOrNull {
                it.text.trim() == currentYear
            }

        initialRadio?.isSelected = true
    }

    private fun initializeMongoDB() {
        val requestedYear = currentYear
        controllerScope.launch {
            textAreaResult.text = "Connecting to MongoDB..."

            try {
                val initializationResult = withContext(Dispatchers.IO) {

                    if (!MongoManage.connect()) {
                        throw IllegalStateException("Unable to connect to MongoDB.")
                    }

                    val collection = MongoManage.select(requestedYear)
                    val count = collection.countDocuments()
                    val availableProducts =
                        collection
                            .distinct<String>(
                                "product",
                                Filters.ne("product", null)
                            )
                            .toList()
                            .sorted()
                    count to availableProducts
                }
                if (requestedYear != currentYear) {
                    return@launch
                }
                val (count, availableProducts) = initializationResult

                products = availableProducts
                updateProductComboBox(products)

                textAreaResult.text = "MongoDB connected. Year $requestedYear selected. Configuration count: $count"

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {

                logger.error("Unable to initialize MongoDB", e)

                textAreaResult.text =
                    "Unable to initialize MongoDB:\n" + (e.message ?: e.javaClass.simpleName)
            }
        }
    }

    private fun updateProductComboBox(
        availableProducts: List<String>
    ) {
        productComboBox.items.setAll(availableProducts)

        if (availableProducts.isNotEmpty()) {
            productComboBox.selectionModel.selectFirst()
        } else {
            productComboBox.selectionModel.clearSelection()
        }
    }

    @FXML
    fun yearSelect() {

        val selectedRadio =
            yearGroup.selectedToggle as? RadioButton ?: return
        val selectedYear = selectedRadio.text.trim()
        if (selectedYear.isBlank()) {
            return
        }

        if (selectedYear == currentYear) {
            return
        }

        currentYear = selectedYear
        archiveYearPath = archiveRootPath + selectedYear

        controllerScope.launch {

            textAreaResult.text = "Selecting year $selectedYear..."

            try {
                val yearResult = withContext(Dispatchers.IO) {
                    val collection =
                        MongoManage.select(selectedYear)

                    val count = collection.countDocuments()

                    val yearProducts = collection
                        .distinct<String>(
                            "product",
                            Filters.ne("product", null)
                        )
                        .toList()
                        .sorted()
                    count to yearProducts
                }

                if (selectedYear != currentYear) {
                    return@launch
                }

                val (count, yearProducts) = yearResult

                products = yearProducts
                updateProductComboBox(products)

                textAreaResult.text = "Year $selectedYear selected. Configuration count: $count"

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {

                logger.error("Failed to select year $selectedYear", e)

                textAreaResult.text =
                    "Failed to select year $selectedYear:\n" + (e.message ?: e.javaClass.simpleName)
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
        val requestedYear = currentYear
        buttonLoad.isDisable = true
        textAreaResult.text = "Loading UCID: $ucidToFind..."

        controllerScope.launch {

            try {
                val config = withContext(Dispatchers.IO) {

                    val collection = MongoManage.select(requestedYear)
                    MongoManage.select(requestedYear)

                    collection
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

                logger.error("Error loading UCID: $ucidToFind", e)

                textAreaResult.text = "Error loading UCID: $ucidToFind\n" + (e.message ?: e.javaClass.simpleName)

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

        val ucidToDelete =
            textFieldUCID.text.trim()

        if (ucidToDelete.isBlank()) {
            textAreaResult.text = "Please enter a UCID to delete."
            return
        }

        val requestedYear = currentYear

        val requestedArchivePath = archiveRootPath + requestedYear

        buttonDelete.isDisable = true

        controllerScope.launch {

            try {
                val result: Any = withContext(Dispatchers.IO) {

                    val collection = MongoManage.select(requestedYear)

                    val config = collection
                        .find(eq("ucid", ucidToDelete))
                        .firstOrNull()

                    if (config == null) {
                        return@withContext DeleteResult.NotFound
                    }

                    val relativeFileName = config.fileName

                    val databaseResult =
                        collection.deleteOne(eq("ucid", ucidToDelete))
                    if (databaseResult.deletedCount != 1L) {
                        return@withContext DeleteResult.DatabaseDeleteFailed
                    }

                    val fileDeleted = deleteFileFromArchive(
                        relativeFileName = relativeFileName,
                        archivePath = requestedArchivePath
                    )

                    if (fileDeleted) {
                        DeleteResult.Success
                    } else {
                        DeleteResult.ArchiveDeleteFailed(relativeFileName)
                    }
                }

                when (result) {

                    DeleteResult.Success -> {
                        textAreaResult.text = "Successfully deleted UCID: $ucidToDelete"

                        textFieldUCID.clear()
                        clearLoadedUCIDFields()

                        ucidDirName = ""
                        ucidFileName = ""
                    }

                    DeleteResult.NotFound -> {
                        textAreaResult.text = "No data found for UCID: $ucidToDelete"
                    }

                    DeleteResult.DatabaseDeleteFailed -> {
                        textAreaResult.text =
                            "Unable to delete database record for UCID: $ucidToDelete.\nThe archive file was NOT deleted."
                    }
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {

                logger.error(
                    "Error deleting UCID: $ucidToDelete", e
                )

                textAreaResult.text =
                    "Error deleting UCID: $ucidToDelete\n" + (e.message ?: e.javaClass.simpleName)

            } finally {
                buttonDelete.isDisable = false
            }
        }
    }

    private fun deleteFileFromArchive(
        relativeFileName: String,
        archivePath: String
    ): Boolean {

        return try {
            val filePath = Paths.get(archivePath, relativeFileName)

            val deleted = Files.deleteIfExists(filePath)

            if (!deleted) {
                logger.warn("Archive file does not exist: $filePath")
            }
            deleted

        } catch (e: IOException) {
            logger.error("Failed to delete archive file: $relativeFileName", e)
            false
        }
    }

    private sealed class DeleteResult {

        data object Success : DeleteResult()
        data object NotFound : DeleteResult()
        data object DatabaseDeleteFailed : DeleteResult()

        data class ArchiveDeleteFailed(val fileName: String) : DeleteResult()
    }

    @FXML
    fun storeConfigData() {

        val requestedYear = currentYear

        buttonStore.isDisable = true

        textAreaResult.text = "Starting to process files for year $requestedYear...\n"

        controllerScope.launch {

            try {
                val summary = withContext(Dispatchers.IO) {
                    processExcelFiles(requestedYear)

                }

                textAreaResult.appendText(
                    "Finished processing files. " +
                            "Processed: ${summary.processed}, " +
                            "skipped: ${summary.skipped}, " +
                            "failed: ${summary.failed}.\n"
                )

                /*
                 * Refresh products and document count after
                 * importing records.
                 */
                if (requestedYear == currentYear) {
                    refreshSelectedYear(requestedYear)
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {

                logger.error(
                    "A critical error occurred during file processing.", e
                )

                textAreaResult.appendText(
                    "ERROR: An unexpected error occurred. Check logs.\n"
                )

            } finally {
                buttonStore.isDisable = false
            }
        }
    }

    private suspend fun processExcelFiles(
        requestedYear: String
    ): ProcessingSummary {

        val collection = MongoManage.select(requestedYear)

        val requestedArchivePath = archiveRootPath + requestedYear

        val validProducts = loadProductList()

        products = validProducts

        withContext(Dispatchers.JavaFx) {
            productComboBox.items.setAll(validProducts)
        }

        if (!Files.isDirectory(downloadPath)) {

            logger.error("Downloads directory not found: $downloadPath")

            withContext(Dispatchers.JavaFx) {
                textAreaResult.appendText("ERROR: Downloads directory $downloadPath not found.\n")
            }

            return ProcessingSummary(
                processed = 0,
                skipped = 0,
                failed = 0
            )
        }

        val excelFiles =
            findExcelFiles(downloadPath)

        withContext(Dispatchers.JavaFx) {
            textAreaResult.appendText("Found ${excelFiles.size} Excel files to process.\n")
        }

        var processed = 0
        var skipped = 0
        var failed = 0

        for (filePath in excelFiles) {

            currentCoroutineContext()
                .ensureActive()

            try {
                val parseResult = parseConfigFromFile(
                    filePath = filePath,
                    validProducts = validProducts,
                    archivePath = requestedArchivePath
                )
                if (parseResult == null) {

                    skipped++

                    logger.warn("File ${filePath.fileName} is not a valid config file.")
                    withContext(Dispatchers.JavaFx) {
                        textAreaResult.appendText("Skipped invalid config file: ${filePath.fileName}\n")
                    }
                    continue
                }

                val (newConfig, dirName) = parseResult

                collection.insertOne(newConfig)

                logger.info("Successfully inserted config from: ${newConfig.fileName}")

                try {
                    moveFileToArchive(sourcePath = filePath, dirName = dirName, archivePath = requestedArchivePath)
                } catch (e: Exception) {

                    /*
                     * Compensating action: remove the database
                     * record if archiving the file fails.
                     */
                    val rollbackResult = collection.deleteOne(eq("ucid", newConfig.ucid))

                    logger.error(
                        "Archive failed for $filePath. Database rollback deleted ${rollbackResult.deletedCount} record(s).",
                        e
                    )

                    throw e
                }

                processed++

                logger.info("Successfully archived file: $filePath")

                withContext(Dispatchers.JavaFx) {
                    textAreaResult.appendText("Processed and archived: ${filePath.fileName}\n")
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {

                failed++

                logger.error("Failed to process file $filePath", e)

                withContext(Dispatchers.JavaFx) {
                    textAreaResult.appendText("ERROR processing file: ${filePath.fileName}. See logs.\n")
                }
            }
        }

        return ProcessingSummary(processed = processed, skipped = skipped, failed = failed)
    }

    private data class ProcessingSummary(val processed: Int, val skipped: Int, val failed: Int)

    private fun loadProductList(): List<String> {

        val resourceName = "/productList.txt"

        return try {
            val inputStream = MainController::class.java.getResourceAsStream(resourceName)
                ?: throw IOException("Resource not found: $resourceName")

            inputStream
                .bufferedReader()
                .use { reader ->
                    reader
                        .readLines()
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .distinct()
                        .sorted()
                }

        } catch (e: IOException) {

            logger.error("Failed to load product list from $resourceName", e)

            emptyList()
        }
    }

    private suspend fun refreshSelectedYear(requestedYear: String) {

        val refreshResult = withContext(Dispatchers.IO) {

            val collection = MongoManage.select(requestedYear)
            val count = collection.countDocuments()
            val refreshedProducts = collection
                .distinct<String>("product", Filters.ne("product", null))
                .toList()
                .sorted()

            count to refreshedProducts
        }

        if (requestedYear != currentYear) {
            return
        }

        val (count, refreshedProducts) = refreshResult

        products = refreshedProducts
        updateProductComboBox(products)

        textAreaResult.appendText("Year $requestedYear now contains $count configurations.\n")
    }

    private fun findExcelFiles(directoryPath: Path): List<Path> {

        return try {
            Files.walk(directoryPath, 1).use { pathStream ->

                pathStream
                    .filter { path ->
                        Files.isRegularFile(path) &&
                                path.fileName
                                    .toString()
                                    .endsWith(".xlsx", ignoreCase = true)
                    }
                    .toList()
            }

        } catch (e: IOException) {

            logger.error("Error walking directory $directoryPath", e)
            emptyList()
        }
    }

    private fun moveFileToArchive(sourcePath: Path, dirName: String, archivePath: String) {
        val archiveDir = Paths.get(archivePath, dirName)
        Files.createDirectories(archiveDir)

        val destinationPath = archiveDir.resolve(sourcePath.fileName)
        Files.move(sourcePath, destinationPath, StandardCopyOption.REPLACE_EXISTING)
    }

    private fun parseConfigFromFile(
        filePath: Path,
        validProducts: List<String>,
        archivePath: String
    ): Pair<Config, String>? {

        return try {
            FileInputStream(filePath.toFile())
                .use { inputStream ->

                    XSSFWorkbook(inputStream)
                        .use { workbook ->

                            val sheet = workbook.getSheetAt(0)
                            val firstCell = sheet.getRow(0)?.getCell(0)
                            if (firstCell?.cellType != CellType.STRING) {
                                return null
                            }

                            val header = firstCell.stringCellValue.trim()
                            if (!header.startsWith("Config")) {
                                return null
                            }

                            val headerWords = header.split(Regex("\\s+"))
                            val dirName = headerWords.getOrNull(2)?.trim().orEmpty()
                            val product = headerWords.getOrNull(3)?.trim().orEmpty()

                            if (dirName.isBlank() || product.isBlank()) {
                                logger.warn("Missing directory or product in header for $filePath")
                                return null
                            }

                            val ucid = readStringCell(workbook = workbook, rowIndex = 1)
                                .substringAfter(" ", "").trim()

                            val exportDate = readStringCell(workbook = workbook, rowIndex = 2)
                                .split(Regex("\\s+"))
                                .getOrNull(2)
                                .orEmpty()
                                .trim()

                            val ope = readStringCell(workbook = workbook, rowIndex = 3)
                                .substringAfter(":", "").trim()

                            val customer = readStringCell(workbook = workbook, rowIndex = 4)
                                .substringAfter(":", "").trim()

                            if (ucid.isBlank()) {
                                logger.warn("UCID is missing in $filePath")
                                return null
                            }

                            if (product !in validProducts) {
                                logger.error("Invalid product $product in $filePath")
                                return null
                            }

                            /*
                             * Store the path relative to the selected
                             * year's archive folder.
                             */
                            val relativeFileName = Paths.get(dirName, filePath.fileName.toString()).toString()

                            val archiveDir = Paths.get(archivePath, dirName)
                            val isUnique =
                                if (Files.isDirectory(archiveDir) && Files.exists(archiveDir.resolve(filePath.fileName))) {
                                    "0"
                                } else {
                                    "1"
                                }

                            val config = Config(
                                product = product,
                                ucid = ucid,
                                exportDate = exportDate,
                                ope = ope,
                                customer = customer,
                                fileName =
                                    relativeFileName,
                                unique = isUnique
                            )

                            config to dirName
                        }
                }

        } catch (e: Exception) {

            logger.error("Could not read or parse Excel file: $filePath", e)
            null
        }
    }

    private fun readStringCell(workbook: XSSFWorkbook, rowIndex: Int): String {

        val sheet = workbook.getSheetAt(0)

        val cell = sheet.getRow(rowIndex)?.getCell(0) ?: return ""

        return when (cell.cellType) {

            CellType.STRING ->
                cell.stringCellValue

            CellType.NUMERIC ->
                cell.numericCellValue.toString()

            CellType.BOOLEAN ->
                cell.booleanCellValue.toString()

            CellType.FORMULA ->
                cell.toString()

            else -> ""
        }
    }

    @FXML
    fun searchByOpe() {

        val opeToFind = opeTextField.text.trim()

        if (opeToFind.isBlank()) {
            ucidTableView.placeholder = Label("Please enter an OPE to search")
            return
        }

        val requestedYear = currentYear

        opeSearchButton.isDisable = true
        ucidTableView.items.clear()

        ucidTableView.placeholder = Label("Loading details for OPE: $opeToFind...")

        controllerScope.launch {

            try {
                val results =
                    withContext(Dispatchers.IO) {
                        fetchUcidDetailsForOpe(ope = opeToFind, year = requestedYear)
                    }

                ucidTableView.items = FXCollections.observableArrayList(results)

                if (results.isEmpty()) {
                    ucidTableView.placeholder = Label("No data found for OPE: $opeToFind.")
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {

                logger.error("Failed to fetch details for OPE: $opeToFind", e)

                ucidTableView.placeholder = Label("Error loading details. See logs for details.")

            } finally {
                opeSearchButton.isDisable = false
            }
        }
    }

    private suspend fun fetchUcidDetailsForOpe(ope: String, year: String): List<UcidDetails> {

        val collection = MongoManage.select(year)

        return collection
            .withDocumentClass<UcidDetails>()
            .find(eq("ope", ope))
            .projection(
                Projections.fields(
                    Projections.include("ucid", "exportDate", "fileName"),
                    Projections.excludeId()
                )
            )
            .toList()
            .map { result ->
                UcidDetails(result.ucid, result.exportDate, result.fileName)
            }
            .sortedByDescending {
                it.exportDate
            }
    }

    @FXML
    fun generateProductReport() {

        val selectedMonthName = monthComboBox.value

        if (selectedMonthName.isNullOrBlank()) {
            productTableView.placeholder = Label("Please select a month.")
            return
        }

        val reportYear = yearTextField.text.trim().ifBlank { currentYear }

        if (
            reportYear.length != 4 || reportYear.toIntOrNull() == null
        ) {
            productTableView.placeholder =
                Label("Enter a valid four-digit year.")
            return
        }

        reportButton.isDisable = true
        productTableView.items.clear()

        productTableView.placeholder = Label("Loading report...")

        controllerScope.launch {

            try {
                val results = withContext(Dispatchers.IO) {
                    fetchProductCounts(monthName = selectedMonthName, year = reportYear)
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
                reportButton.isDisable = false
            }
        }
    }

    private suspend fun fetchProductCounts(monthName: String, year: String): List<ProductCount> {

        val collection =
            MongoManage.select(year)

        val monthNumber = Month.entries
            .first { it.getDisplayName(TextStyle.FULL, Locale.ENGLISH) == monthName }

        val monthString = monthNumber
            .toString()
            .padStart(2, '0')

        val dateRegex = "^$year-$monthString-.*"

        val pipeline =
            listOf(
                Aggregates.match(
                    Filters.and(
                        Filters.regex("exportDate", dateRegex),
                        Filters.type("product", BsonType.STRING)
                    )
                ),
                Aggregates.group("\$product", Accumulators.sum("count", 1)),
                Aggregates.project(
                    Projections.fields(
                        Projections.computed("product", "\$_id"),
                        Projections.include("count"),
                        Projections.excludeId()
                    )
                )
            )

        return collection
            .aggregate<AggregationResult>(
                pipeline
            )
            .toList()
            .mapNotNull { result ->
                result.product?.let {
                    ProductCount(product = it, count = result.count)
                }
            }
            .sortedByDescending {
                it.count
            }
    }

    @FXML
    fun generateOpportunityReport() {

        val selectedProduct = productComboBox.value

        if (selectedProduct.isNullOrBlank()) {
            opportunityTableView.placeholder = Label("Select a product.")
            return
        }

        val requestedYear = productYearTextField
            .text
            .trim()
            .ifBlank { currentYear }

        if (
            requestedYear.length != 4 || requestedYear.toIntOrNull() == null
        ) {
            opportunityTableView.placeholder = Label("Enter a valid four-digit year.")
            return
        }

        productButton.isDisable = true
        opportunityTableView.items.clear()

        opportunityTableView.placeholder = Label("Loading report...")

        controllerScope.launch {

            try {
                val results =
                    withContext(Dispatchers.IO) {
                        fetchRecentUcidInfo(product = selectedProduct, year = requestedYear)
                    }

                opportunityTableView.items
                    .setAll(results)

                if (results.isEmpty()) {
                    opportunityTableView.placeholder = Label("No opportunities found.")
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {

                logger.error("Failed to generate opportunity report", e)

                opportunityTableView.placeholder = Label("Error loading report. See logs for details.")

            } finally {
                productButton.isDisable = false
            }
        }
    }

    private suspend fun fetchRecentUcidInfo(product: String, year: String): List<ProductOpportunity> {

        val collection = MongoManage.select(year)

        val pipeline = listOf(
            Aggregates.match(
                eq("product", product)
            ),
            Aggregates.sort(
                Sorts.descending("exportDate")
            ),
            Aggregates.group(
                "\$ope", Accumulators.first("ope", "\$ope"),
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
            Aggregates.sort(Sorts.descending("exportDate"))
        )

        return collection
            .withDocumentClass<ProductOpportunity>()
            .aggregate(pipeline)
            .toList()
    }

    @FXML
    fun quit() {
        shutdown()
        Platform.exit()
    }

    fun shutdown() {
        controllerScope.cancel()
        MongoManage.disconnect()
    }
}