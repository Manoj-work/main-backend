package com.medhir.rest.repository.accountantModule;

import com.medhir.rest.model.accountantModule.Customer;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

//public interface CustomerRepository extends MongoRepository<Customer, String> {
//    Optional<Customer> findByCustomerId(String customerId);
//    List<Customer> findAllByCustomerIdIn(Set<String> customerIds);
//    Boolean existsByCustomerId(String customerId);
//    Boolean existsByEmail(String email);
//    List<Customer> findByLeadId(String leadId);
//    Optional<Customer> findByEmail(String email);
//    List<Customer> findByCustomerNameContainingIgnoreCase(String customerName);
//    List<Customer> findByEmailContainingIgnoreCase(String email);
//
//    // New method to find customer by phone number
//    Optional<Customer> findByContactNumber(String contactNumber);
//    Boolean existsByContactNumber(String contactNumber);
//
//}


public interface CustomerRepository extends MongoRepository<Customer, String> {

    List<Customer> findByCompanyId(String companyId);

    Optional<Customer> findByCustomerIdAndCompanyId(String customerId, String companyId);

    List<Customer> findByLeadIdAndCompanyId(String leadId, String companyId);

    Optional<Customer> findByEmailAndCompanyId(String email, String companyId);

    boolean existsByEmailAndCompanyId(String email, String companyId);

    boolean existsByContactNumberAndCompanyId(String contactNumber, String companyId);
}