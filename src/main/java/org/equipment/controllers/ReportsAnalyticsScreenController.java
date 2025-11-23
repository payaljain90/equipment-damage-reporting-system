package org.equipment.controllers;

import java.io.File;
import java.io.FileOutputStream;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.equipment.models.Complaint;
import org.equipment.utils.DBUtil;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Document;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class ReportsAnalyticsScreenController {

    @FXML
    private VBox dynamicChartContainer;

    @FXML
    private Label dynamicChartLabel;

    @FXML
    private BarChart<String, Number> dynamicChart;

    @FXML
    private PieChart pieChartStatus;

    @FXML
    private ComboBox<String> chartSelectionCombo;

    @FXML
    private ComboBox<String> statusCombo;

    @FXML
    private ComboBox<String> urgencyCombo;

    @FXML
    private DatePicker fromDatePicker;

    @FXML
    private DatePicker toDatePicker;

    @FXML
    private Button applyFilterBtn;

    @FXML
    private Button resetFilterBtn;

    @FXML
    private Button exportPdfBtn;

    @FXML
    private Button exportExcelBtn;

    @FXML
    public void initialize() {
        // Initialize status and urgency ComboBoxes
        statusCombo.getItems().addAll("All", "pending", "in_progress", "awaiting_feedback", "resolved");
        statusCombo.getSelectionModel().selectFirst();

        urgencyCombo.getItems().addAll("All", "low", "medium", "high");
        urgencyCombo.getSelectionModel().selectFirst();

        setupChartSelection();

        // Load default charts
        ObservableList<Complaint> initialData = getFilteredData();
        loadDynamicChart(initialData);
        loadPieChart(initialData);

        // Apply Filters
        applyFilterBtn.setOnAction(event -> {
            ObservableList<Complaint> filtered = getFilteredData();
            loadDynamicChart(filtered);
            loadPieChart(filtered);
        });

        // Reset Filters
        resetFilterBtn.setOnAction(event -> {
            fromDatePicker.setValue(null);
            toDatePicker.setValue(null);
            statusCombo.getSelectionModel().selectFirst();
            urgencyCombo.getSelectionModel().selectFirst();

            ObservableList<Complaint> allData = getFilteredData();
            loadDynamicChart(allData);
            loadPieChart(allData);
        });

        // Export PDF
        exportPdfBtn.setOnAction(event -> exportPDF(getFilteredData()));

        // Export Excel
        exportExcelBtn.setOnAction(event -> exportExcel(getFilteredData()));
    }

    private void setupChartSelection() {
        chartSelectionCombo.getItems().addAll(
                "Complaints per Department",
                "Monthly Complaint Trends",
                "Complaint Overview"
        );
        chartSelectionCombo.getSelectionModel().selectFirst();

        chartSelectionCombo.setOnAction(event -> {
            ObservableList<Complaint> filtered = getFilteredData();
            String selected = chartSelectionCombo.getValue();
            loadDynamicChart(filtered, selected);
        });
    }

    private void loadDynamicChart(ObservableList<Complaint> data) {
        loadDynamicChart(data, chartSelectionCombo.getValue());
    }

    private void loadDynamicChart(ObservableList<Complaint> data, String chartName) {
        if (dynamicChartContainer.getChildren().size() > 1)
            dynamicChartContainer.getChildren().remove(1);

        if (chartName.equals("Complaints per Department")) {
            dynamicChartLabel.setText("Complaints per Department");
            dynamicChartContainer.getChildren().add(createComplaintsPerDeptChart(data));

        } else if (chartName.equals("Monthly Complaint Trends")) {
            dynamicChartLabel.setText("Monthly Complaint Trends");
            dynamicChartContainer.getChildren().add(createMonthlyTrendsChart(data));

        } else if (chartName.equals("Complaint Overview")) {
            dynamicChartLabel.setText("Complaint Overview");
            dynamicChartContainer.getChildren().add(createComplaintOverviewChart(data));
        }
    }

    private void loadPieChart(ObservableList<Complaint> data) {
        Map<String, Integer> statusMap = new HashMap<>();
        for (Complaint c : data) {
            statusMap.put(c.getStatus(), statusMap.getOrDefault(c.getStatus(), 0) + 1);
        }

        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
        statusMap.forEach((status, count) -> pieData.add(new PieChart.Data(status, count)));
        pieChartStatus.setData(pieData);
    }

    // --- Chart creation methods ---
    private BarChart<String, Number> createComplaintsPerDeptChart(ObservableList<Complaint> data) {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Departments");
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("No. of Complaints");

        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setPrefWidth(640);
        chart.setPrefHeight(280);

        Map<String, Integer> deptMap = new HashMap<>();
        for (Complaint c : data) {
            deptMap.put(c.getDepartment(), deptMap.getOrDefault(c.getDepartment(), 0) + 1);
        }

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Complaints");
        deptMap.forEach((dept, count) -> series.getData().add(new XYChart.Data<>(dept, count)));

        chart.getData().add(series);
        return chart;
    }

    private LineChart<String, Number> createMonthlyTrendsChart(ObservableList<Complaint> data) {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Month");
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Complaints");

        LineChart<String, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setPrefWidth(640);
        chart.setPrefHeight(280);

        Map<String, Integer> monthMap = new HashMap<>();
        for (Complaint c : data) {
            String month = c.getCreatedAt().getYear() + "-" + String.format("%02d", c.getCreatedAt().getMonthValue());
            monthMap.put(month, monthMap.getOrDefault(month, 0) + 1);
        }

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Monthly Complaints");
        monthMap.forEach((month, count) -> series.getData().add(new XYChart.Data<>(month, count)));

        chart.getData().add(series);
        return chart;
    }

    private BarChart<String, Number> createComplaintOverviewChart(ObservableList<Complaint> data) {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Status");
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Count");

        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setPrefWidth(640);
        chart.setPrefHeight(280);

        Map<String, Integer> statusMap = new HashMap<>();
        for (Complaint c : data) {
            statusMap.put(c.getStatus(), statusMap.getOrDefault(c.getStatus(), 0) + 1);
        }

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Complaints");
        statusMap.forEach((status, count) -> series.getData().add(new XYChart.Data<>(status, count)));

        chart.getData().add(series);
        return chart;
    }

    // --- Data fetching ---
    private ObservableList<Complaint> getFilteredData() {
        ObservableList<Complaint> list = FXCollections.observableArrayList();
        StringBuilder query = new StringBuilder(
                "SELECT c.*, l.location_name, l.department " +
                        "FROM complaints c " +
                        "JOIN locations l ON c.location_id = l.location_id WHERE 1=1"
        );

        if (fromDatePicker.getValue() != null) query.append(" AND c.created_at >= '").append(fromDatePicker.getValue()).append("'");
        if (toDatePicker.getValue() != null) query.append(" AND c.created_at <= '").append(toDatePicker.getValue()).append("'");
        if (statusCombo.getValue() != null && !statusCombo.getValue().equals("All")) query.append(" AND c.status = '").append(statusCombo.getValue()).append("'");
        if (urgencyCombo.getValue() != null && !urgencyCombo.getValue().equals("All")) query.append(" AND c.urgency = '").append(urgencyCombo.getValue()).append("'");

        try {
            ResultSet rs = DBUtil.executeQuery(query.toString());
            while (rs != null && rs.next()) {
                Complaint c = new Complaint();
                c.setComplaintId(rs.getInt("complaint_id"));
                c.setComplaintCode(rs.getString("complaint_code"));
                c.setUsername(rs.getString("username"));
                c.setEquipmentId(rs.getInt("equipment_id"));
                c.setLocationId(rs.getInt("location_id"));
                c.setDescription(rs.getString("description"));
                c.setUrgency(rs.getString("urgency"));
                c.setStatus(rs.getString("status"));
                c.setAssignedAdmin(rs.getString("assigned_admin"));
                c.setUserFeedback(rs.getString("user_feedback"));
                c.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                c.setFeedbackAt(rs.getTimestamp("feedback_at") != null ? rs.getTimestamp("feedback_at").toLocalDateTime() : null);
                c.setLocationName(rs.getString("location_name"));
                c.setDepartment(rs.getString("department"));
                list.add(c);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return list;
    }

    // --- PDF Export ---
    private void exportPDF(ObservableList<Complaint> data) {
        Document document = new Document();
        String fileName = "Complaint_Report_" + LocalDate.now() + ".pdf";
        try {
            PdfWriter.getInstance(document, new FileOutputStream(fileName));
            document.open();

            Font titleFont = new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD, BaseColor.BLUE);
            Paragraph title = new Paragraph("Complaint Report", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            document.add(new Paragraph("Generated on: " + LocalDate.now().format(DateTimeFormatter.ISO_DATE)));
            document.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(6);
            table.setWidthPercentage(100);
            table.setSpacingBefore(10f);
            table.setSpacingAfter(10f);

            Font headerFont = new Font(Font.FontFamily.HELVETICA, 12, Font.BOLD, BaseColor.WHITE);
            BaseColor headerColor = BaseColor.DARK_GRAY;
            String[] columns = {"ID", "Code", "Department", "Status", "Urgency", "Created At"};

            for (String col : columns) {
                PdfPCell cell = new PdfPCell(new Phrase(col, headerFont));
                cell.setBackgroundColor(headerColor);
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
            }

            BaseColor rowColor1 = new BaseColor(224, 224, 224);
            BaseColor rowColor2 = BaseColor.WHITE;
            int rowIndex = 0;
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

            for (Complaint c : data) {
                BaseColor bgColor = (rowIndex % 2 == 0) ? rowColor1 : rowColor2;
                table.addCell(createCell(String.valueOf(c.getComplaintId()), bgColor));
                table.addCell(createCell(c.getComplaintCode() != null ? c.getComplaintCode() : "", bgColor));
                table.addCell(createCell(c.getDepartment() != null ? c.getDepartment() : "", bgColor));
                table.addCell(createCell(c.getStatus() != null ? c.getStatus() : "", bgColor));
                table.addCell(createCell(c.getUrgency() != null ? c.getUrgency() : "", bgColor));
                table.addCell(createCell(c.getCreatedAt() != null ? c.getCreatedAt().format(dtf) : "", bgColor));
                rowIndex++;
            }

            document.add(table);
            System.out.println("PDF will be saved at: " + new File(fileName).getAbsolutePath());
            System.out.println("PDF exported: " + fileName);

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (document.isOpen()) document.close();
        }
    }

    private PdfPCell createCell(String text, BaseColor bgColor) {
        PdfPCell cell = new PdfPCell(new Phrase(text));
        cell.setBackgroundColor(bgColor);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        return cell;
    }

    // --- Excel Export ---
    private void exportExcel(ObservableList<Complaint> data) {
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Complaints");

        CellStyle headerStyle = workbook.createCellStyle();
        org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setColor(IndexedColors.WHITE.getIndex());
        headerStyle.setFont(headerFont);
        headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        headerStyle.setAlignment(HorizontalAlignment.CENTER);

        Row header = sheet.createRow(0);
        String[] columns = {"ID", "Code", "Department", "Status", "Urgency", "Created At"};
        for (int i = 0; i < columns.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(columns[i]);
            cell.setCellStyle(headerStyle);
        }

        CellStyle rowStyle1 = workbook.createCellStyle();
        rowStyle1.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        rowStyle1.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        CellStyle rowStyle2 = workbook.createCellStyle();
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        int rowNum = 1;

        for (Complaint c : data) {
            Row row = sheet.createRow(rowNum);
            CellStyle rowStyle = (rowNum % 2 == 0) ? rowStyle1 : rowStyle2;

            Cell cell0 = row.createCell(0);
            cell0.setCellValue(c.getComplaintId());
            cell0.setCellStyle(rowStyle);

            Cell cell1 = row.createCell(1);
            cell1.setCellValue(c.getComplaintCode());
            cell1.setCellStyle(rowStyle);

            Cell cell2 = row.createCell(2);
            cell2.setCellValue(c.getDepartment());
            cell2.setCellStyle(rowStyle);

            Cell cell3 = row.createCell(3);
            cell3.setCellValue(c.getStatus());
            cell3.setCellStyle(rowStyle);

            Cell cell4 = row.createCell(4);
            cell4.setCellValue(c.getUrgency());
            cell4.setCellStyle(rowStyle);

            Cell cell5 = row.createCell(5);
            if (c.getCreatedAt() != null) cell5.setCellValue(c.getCreatedAt().format(dtf));
            else cell5.setCellValue("");
            cell5.setCellStyle(rowStyle);

            rowNum++;
        }

        for (int i = 0; i < columns.length; i++) sheet.autoSizeColumn(i);

        String fileName = "Complaint_Report_" + LocalDate.now() + ".xlsx";
        try (FileOutputStream fileOut = new FileOutputStream(fileName)) {
            workbook.write(fileOut);
            System.out.println("Excel will be saved at: " + new File(fileName).getAbsolutePath());
            System.out.println("Excel exported: " + fileName);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try { workbook.close(); } catch (Exception ex) { ex.printStackTrace(); }
        }
    }
}


























