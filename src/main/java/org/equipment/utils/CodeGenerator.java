package org.equipment.utils;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class CodeGenerator {

    public static String generateComplaintCode() {
        String code = "";
        try {
            // Get today's date in required format
            String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));

            // Get last complaint code for today (if any)
            String query = "SELECT complaint_code FROM complaints " +
                           "WHERE complaint_code LIKE 'CMP" + datePart + "%' " +
                           "ORDER BY complaint_id DESC LIMIT 1";
            ResultSet rs = DBUtil.executeQuery(query);

            int nextId = 1;
            if (rs != null && rs.next()) {
                String lastCode = rs.getString("complaint_code");
                // Extract the number part at the end (e.g., CMP20251030005 → 5)
                String numberPart = lastCode.substring(lastCode.length() - 3);
                nextId = Integer.parseInt(numberPart) + 1;
            }

            // Generate new code with leading zeros (CMPYYYYMMDDXXX)
            code = "CMP" + datePart + String.format("%03d", nextId);

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return code;
    }
}
