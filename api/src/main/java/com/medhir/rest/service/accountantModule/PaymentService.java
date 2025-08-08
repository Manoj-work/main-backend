package com.medhir.rest.service.accountantModule;

import com.medhir.rest.dto.accountantModule.PaymentDTO;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.model.accountantModule.PaymentModel;
import com.medhir.rest.model.accountantModule.VendorModel;
import com.medhir.rest.model.company.CompanyModel;
import com.medhir.rest.repository.accountantModule.PaymentRepository;
import com.medhir.rest.service.company.CompanyService;
import com.medhir.rest.utils.MinioService;
import com.medhir.rest.utils.SnowflakeIdGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final BillService billService;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final MinioService minioService;
    private final VendorService vendorService;
    private final CompanyService companyService;

    public PaymentModel createPayment(PaymentModel payment, MultipartFile paymentProof) {
        payment.setPaymentId("PAY" + snowflakeIdGenerator.nextId());

        // Normalize credit input scale to 4 decimal places
        BigDecimal adjustedCredits = payment.getAdjustedAmountFromCredits() != null
                ? payment.getAdjustedAmountFromCredits().setScale(4, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        // Handle vendor credit adjustment if applicable
        if (adjustedCredits.compareTo(BigDecimal.ZERO) > 0) {

            // Validate vendor exists
            VendorModel vendor = vendorService.getVendorById(payment.getVendorId());

            // Normalize vendor's total credit
            BigDecimal totalVendorCredit = vendor.getTotalCredit() != null
                    ? vendor.getTotalCredit().setScale(4, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            // Check if vendor has sufficient credit
            if (totalVendorCredit.compareTo(adjustedCredits) < 0) {
                throw new IllegalArgumentException("Insufficient vendor credits. Available: " +
                        totalVendorCredit + ", Requested: " + adjustedCredits);
            }

            // Create and attach adjusted payment entry
            VendorModel.AdjustedPayments adjustedPayment = new VendorModel.AdjustedPayments();
            adjustedPayment.setAdjustedAmount(adjustedCredits.toPlainString());
            adjustedPayment.setAdjustedDate(payment.getPaymentDate());
            adjustedPayment.setAdjustedPaymentId(payment.getPaymentId());

            List<VendorModel.AdjustedPayments> existingAdjustedPayments = vendor.getAdjustedPayments();
            if (existingAdjustedPayments == null) {
                existingAdjustedPayments = new ArrayList<>();
            }
            existingAdjustedPayments.add(adjustedPayment);
            vendor.setAdjustedPayments(existingAdjustedPayments);

            // Update vendor's total credit
            BigDecimal newTotalCredit = totalVendorCredit.subtract(adjustedCredits);
            vendor.setTotalCredit(newTotalCredit);

            // Save updated vendor
            vendorService.updateVendorCreditsFromPayment(vendor);
        }

        // Handle payment proof upload
        if (paymentProof != null && !paymentProof.isEmpty()) {
            String url = minioService.uploadPaymentProof(paymentProof, payment.getPaymentId());
            payment.setPaymentProofUrl(url);
        }

        // Update each bill with paid amount and status
        if (payment.getBillPayments() != null) {
            for (PaymentModel.BillPaymentDetail detail : payment.getBillPayments()) {
                billService.updateBillPaymentDetails(
                        detail.getBillId(),
                        detail.getPaidAmount(),
                        payment.getPaymentId()
                );
            }
        }

        // Save payment to DB
        return paymentRepository.save(payment);
    }
    public PaymentModel updatePayment(PaymentModel updatedPayment, MultipartFile paymentProof) {
        PaymentModel existing = paymentRepository.findByPaymentId(updatedPayment.getPaymentId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + updatedPayment.getPaymentId()));

        // Update basic fields
        existing.setPaymentMethod(updatedPayment.getPaymentMethod());
        existing.setBankAccount(updatedPayment.getBankAccount());
        existing.setPaymentTransactionId(updatedPayment.getPaymentTransactionId());
        existing.setPaymentDate(updatedPayment.getPaymentDate());
        existing.setTotalAmount(updatedPayment.getTotalAmount());
        existing.setTdsApplied(updatedPayment.isTdsApplied());
        existing.setNotes(updatedPayment.getNotes());
        existing.setVendorId(updatedPayment.getVendorId());
        // Normalize adjusted credit amount
        BigDecimal adjustedCredits = updatedPayment.getAdjustedAmountFromCredits() != null
                ? updatedPayment.getAdjustedAmountFromCredits().setScale(4, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        existing.setAdjustedAmountFromCredits(adjustedCredits);

        // Handle vendor credit adjustment if applicable
        if (adjustedCredits.compareTo(BigDecimal.ZERO) > 0) {

            VendorModel vendor = vendorService.getVendorById(updatedPayment.getVendorId());

            BigDecimal totalVendorCredit = vendor.getTotalCredit() != null
                    ? vendor.getTotalCredit().setScale(4, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            if (totalVendorCredit.compareTo(adjustedCredits) < 0) {
                throw new IllegalArgumentException("Insufficient vendor credits. Available: " +
                        totalVendorCredit + ", Requested: " + adjustedCredits);
            }

            VendorModel.AdjustedPayments adjustedPayment = new VendorModel.AdjustedPayments();
            adjustedPayment.setAdjustedAmount(adjustedCredits.toPlainString());
            adjustedPayment.setAdjustedDate(updatedPayment.getPaymentDate());
            adjustedPayment.setAdjustedPaymentId(updatedPayment.getPaymentId());

            List<VendorModel.AdjustedPayments> existingAdjustedPayments = vendor.getAdjustedPayments();
            if (existingAdjustedPayments == null) {
                existingAdjustedPayments = new ArrayList<>();
            }
            existingAdjustedPayments.add(adjustedPayment);
            vendor.setAdjustedPayments(existingAdjustedPayments);

            BigDecimal newTotalCredit = totalVendorCredit.subtract(adjustedCredits);
            vendor.setTotalCredit(newTotalCredit);

            vendorService.updateVendorCreditsFromPayment(vendor);
        }

        // Update bill payments if present
        if (updatedPayment.getBillPayments() != null) {
            existing.setBillPayments(updatedPayment.getBillPayments());
            for (PaymentModel.BillPaymentDetail detail : updatedPayment.getBillPayments()) {
                billService.updateBillPaymentDetails(
                        detail.getBillId(),
                        detail.getPaidAmount(),
                        updatedPayment.getPaymentId()
                );
            }
        }

        // Upload payment proof if provided
        if (paymentProof != null && !paymentProof.isEmpty()) {
            String url = minioService.uploadPaymentProof(paymentProof, updatedPayment.getPaymentId());
            existing.setPaymentProofUrl(url);
        }

        return paymentRepository.save(existing);
    }

    public List<PaymentModel> getAllPayments() {
        return paymentRepository.findAll();
    }

    public PaymentModel getPaymentByPaymentId(String paymentId) {
        return paymentRepository.findByPaymentId(paymentId)
                .orElseThrow(()-> new ResourceNotFoundException("Payment not found with id : " + paymentId));
    }

    public PaymentDTO getPaymentDTOById(String paymentId) {
        PaymentModel payment = getPaymentByPaymentId(paymentId);
        return mapToDTO(payment);
    }

    public List<PaymentDTO> getAllPaymentDTOs() {
        return getAllPayments().stream().map(this::mapToDTO).toList();
    }

    private PaymentDTO mapToDTO(PaymentModel payment) {
        VendorModel vendor = null;
        String vendorName = null;
        CompanyModel company = null;
        String companyName= null;
        String gstin = payment.getGstin();
        if (payment.getVendorId() != null) {
            try {
                vendor = vendorService.getVendorById(payment.getVendorId());
                company = companyService.getCompanyById(payment.getCompanyId()).orElse(null);
                if (vendor != null) {
                    vendorName = vendor.getVendorName();
                    if (company != null) {
                        companyName = company.getName();
                    }
                    gstin = vendor.getGstin();
                }
            } catch (ResourceNotFoundException e) {
                // vendorName remains null, gstin remains as in payment
            }
        }
        return PaymentDTO.builder()
                .paymentId(payment.getPaymentId())
                .vendorId(payment.getVendorId())
                .vendorName(vendorName)
                .companyId(payment.getCompanyId())
                .companyName(companyName)
                .gstin(gstin)
                .paymentMethod(payment.getPaymentMethod())
                .bankAccount(payment.getBankAccount())
                .paymentTransactionId(payment.getPaymentTransactionId())
                .paymentDate(payment.getPaymentDate())
                .totalAmount(payment.getTotalAmount())
                .adjustedAmountFromCredits(payment.getAdjustedAmountFromCredits())
                .tdsApplied(payment.isTdsApplied())
                .notes(payment.getNotes())
                .paymentProofUrl(payment.getPaymentProofUrl())
                .billPayments(payment.getBillPayments().stream()
                        .map(this::mapBillPayments)
                        .toList())
                .build();
    }

    private PaymentDTO.BillPaymentDTO mapBillPayments(PaymentModel.BillPaymentDetail billPayments) {
        return PaymentDTO.BillPaymentDTO.builder()
                .billId(billPayments.getBillId())
                .paidAmount(billPayments.getPaidAmount())
                .build();
    }
}