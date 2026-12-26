package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.util.EmailService;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterBillResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.BILL_EMAIL_SUBJECT;
import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.BILL_EMAIL_TEXT;

@Service
@RequiredArgsConstructor
public class BillEmailService {
    private static final DateTimeFormatter MONTH_FORMAT=DateTimeFormatter.ofPattern("MMMM yyyy",Locale.ENGLISH);
    private static final DateTimeFormatter DATE_FORMAT=DateTimeFormatter.ofPattern("d MMMM yyyy",Locale.ENGLISH);

    private final BillingService billingService;
    private final EmailService emailService;

    //throws a MailException if the email cannot be sent
    public void sendBill(Long billId) {
        CustomerMeterBillResponse bill=billingService.getBill(billId);
        //some old readings have no month
        YearMonth month=bill.getBillingMonth()==null ? YearMonth.from(bill.getGeneratedAt()) : bill.getBillingMonth();
        String period=month.format(MONTH_FORMAT);
        String customerName=bill.getCustomerName()==null ? "customer" : bill.getCustomerName();
        String text=BILL_EMAIL_TEXT.formatted(customerName,bill.getBillNumber(),bill.getMeterNumber(),period,
                bill.getPreviousReading(),bill.getCurrentReading(),bill.getUnitsConsumed(),
                bill.getTotalAmount().toPlainString(),bill.getDueDate().format(DATE_FORMAT));
        emailService.sendEmail(bill.getCustomerEmail(),BILL_EMAIL_SUBJECT+period,text);
    }
}
