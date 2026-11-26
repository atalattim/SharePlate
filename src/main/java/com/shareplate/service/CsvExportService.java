package com.shareplate.service;

import com.shareplate.entity.Donation;
import com.shareplate.util.TimeUtil;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CsvExportService {

    public String exportDonationsCsv(List<Donation> donations) {
        StringBuilder sb = new StringBuilder();
        sb.append("ID,Food Name,Category,Quantity (kg),Servings,Status,Donor,Pickup Address,Prepared At (IST),Expires At (IST)\n");
        for (Donation d : donations) {
            sb.append(csv(d.getId())).append(',')
              .append(csv(d.getFoodName())).append(',')
              .append(csv(d.getCategory())).append(',')
              .append(d.getQuantityKg() != null ? d.getQuantityKg().toPlainString() : "0").append(',')
              .append(d.getServings()).append(',')
              .append(csv(d.getStatus().name())).append(',')
              .append(csv(d.getDonor() != null ? d.getDonor().getFullName() : "")).append(',')
              .append(csv(d.getPickupAddress())).append(',')
              .append(csv(TimeUtil.formatIst(d.getPreparedAt()))).append(',')
              .append(csv(TimeUtil.formatIst(d.getExpiresAt()))).append('\n');
        }
        return sb.toString();
    }

    private String csv(String value) {
        if (value == null) return "\"\"";
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
