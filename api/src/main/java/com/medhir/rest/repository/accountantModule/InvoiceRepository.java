package com.medhir.rest.repository.accountantModule;

import com.medhir.rest.model.accountantModule.Invoice;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends MongoRepository<Invoice,String> {
    boolean existsByInvoiceNumber(String invoiceNumber);

    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    List<Invoice> findAllByProjectId(String projectId);

    List<Invoice> findAllByCompanyId(String companyId);

    Optional<Invoice> findByInvoiceNumberAndCompanyId(String invoiceNumber, String companyId);

    List<Invoice> findAllByProjectIdAndCompanyId(String projectId, String companyId);

    boolean existsByInvoiceNumberAndCompanyId(String invoiceNumber, String companyId);


}
