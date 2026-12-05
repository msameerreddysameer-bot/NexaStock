package com.gadgetgalaxy.util;

import com.gadgetgalaxy.model.Customer;
import com.gadgetgalaxy.model.Sale;
import com.gadgetgalaxy.model.SaleItem;
import com.gadgetgalaxy.model.User;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Formats and saves text invoices to the writable invoices directory.
 */
public final class InvoiceGenerator {

    private static final String INVOICE_DIR = "invoices";

    private InvoiceGenerator() {}

    /**
     * Formats an invoice as printable text without performing any file writes.
     */
    public static String formatInvoice(Sale sale, List<SaleItem> items, Customer customer, User soldBy, Map<Integer, String> productNames) {
        StringBuilder sb = new StringBuilder();
        String border = "========================================================\n";
        String doubleBorder = "========================================================\n";

        sb.append(doubleBorder);
        sb.append("                    NEXASTOCK STORE                     \n");
        sb.append("         Electronics Inventory & Sales Manager          \n");
        sb.append("         102 Tech Boulevard, Colombo, Sri Lanka         \n");
        sb.append("               Tel: +94 11 234 5678                     \n");
        sb.append(doubleBorder);

        sb.append(String.format("Invoice No : %-20s\n", sale.getInvoiceNo()));
        String dateStr = sale.getSaleDate() != null
                ? sale.getSaleDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                : "N/A";
        sb.append(String.format("Date       : %-20s\n", dateStr));
        sb.append(String.format("Sold By    : %-20s\n", soldBy != null ? soldBy.getFullName() : "System"));
        sb.append(String.format("Status     : %-20s\n", sale.getSaleStatus()));
        sb.append(border);

        sb.append("CUSTOMER DETAILS:\n");
        if (customer != null) {
            sb.append(String.format("Name   : %s\n", customer.getCustomerName()));
            sb.append(String.format("Phone  : %s\n", customer.getPhone()));
            if (customer.getEmail() != null && !customer.getEmail().isEmpty()) {
                sb.append(String.format("Email  : %s\n", customer.getEmail()));
            }
        } else {
            sb.append("Walk-in Customer / Guest\n");
        }
        sb.append(border);

        sb.append(String.format("%-25s %-5s %-12s %-12s\n", "Item Description", "Qty", "Price", "Subtotal"));
        sb.append(border);

        for (SaleItem item : items) {
            String name = productNames != null
                    ? productNames.getOrDefault(item.getProductId(), "Product ID: " + item.getProductId())
                    : "Product ID: " + item.getProductId();
            if (name.length() > 24) {
                name = name.substring(0, 21) + "...";
            }
            sb.append(String.format("%-25s %-5d LKR %-9.2f LKR %-9.2f\n",
                    name,
                    item.getQuantity(),
                    item.getUnitPrice(),
                    item.getSubtotal()));
        }
        sb.append(border);

        sb.append(String.format("GRAND TOTAL:                             LKR %.2f\n", sale.getTotalAmount()));
        sb.append(String.format("Payment Method:                               %-15s\n",
                sale.getPaymentMethod() != null ? sale.getPaymentMethod().name() : ""));
        sb.append(doubleBorder);
        sb.append("              Thank you for shopping at NexaStock!      \n");
        sb.append("             Warranties are valid from purchase date.    \n");
        sb.append(doubleBorder);

        return sb.toString();
    }

    /**
     * Generates a formatted text invoice and writes it to disk.
     */
    public static String generateInvoice(Sale sale, List<SaleItem> items, Customer customer, User soldBy, Map<Integer, String> productNames) throws IOException {
        String invoiceContent = formatInvoice(sale, items, customer, soldBy, productNames);
        String filename = sale.getInvoiceNo().replace("-", "_") + ".txt";
        FileUtil.writeTextFile(INVOICE_DIR, filename, invoiceContent);
        return invoiceContent;
    }
}
