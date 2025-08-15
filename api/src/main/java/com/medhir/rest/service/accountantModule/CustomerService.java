//package com.medhir.rest.service.accountantModule;
//
//import com.medhir.rest.dto.accountantModule.CustomerCreateDTO;
//import com.medhir.rest.dto.accountantModule.CustomerResponse;
//import com.medhir.rest.dto.accountantModule.CustomerUpdateDTO;
//import com.medhir.rest.exception.DuplicateResourceException;
//import com.medhir.rest.exception.ResourceNotFoundException;
//import com.medhir.rest.model.accountantModule.Customer;
//import com.medhir.rest.repository.accountantModule.CustomerRepository;
//import com.medhir.rest.utils.SnowflakeIdGenerator;
//import lombok.RequiredArgsConstructor;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Service;
//
//import java.util.List;
//
//@Service
//@RequiredArgsConstructor
//public class CustomerService {
//
//    private final CustomerRepository customerRepository;
////    private final SnowflakeIdGenerator snowflakeIdGenerator;
//
//    @Autowired
//    private SnowflakeIdGenerator snowflakeIdGenerator;
//
//
//    public Customer createCustomerFromDTO(CustomerCreateDTO customerDTO) {
//        // Check if customer with same email already exists
//        if (customerRepository.existsByEmail(customerDTO.getEmail())) {
//            throw new DuplicateResourceException("Customer with email " + customerDTO.getEmail() + " already exists");
//        }
//        if (customerRepository.existsByContactNumber(customerDTO.getContactNumber())) {
//            throw new DuplicateResourceException("Customer with phone number " + customerDTO.getContactNumber() + " already exists");
//        }
//
//        Customer customer = Customer.builder()
//                .customerId("CUS-" + snowflakeIdGenerator.nextId())
//                .customerName(customerDTO.getCustomerName())
//                .companyName(customerDTO.getCompanyName())
//                .email(customerDTO.getEmail())
//                .contactNumber(customerDTO.getContactNumber())
//                .address(customerDTO.getAddress())
//                .gst(customerDTO.getGst())
//                .leadId(customerDTO.getLeadId())
//                .addressDetails(customerDTO.getAddressDetails() != null ?
//                    Customer.AddressDetails.builder()
//                        .address(customerDTO.getAddressDetails().getAddress())
//                        .city(customerDTO.getAddressDetails().getCity())
//                        .state(customerDTO.getAddressDetails().getState())
//                        .build() : null)
//                .build();
//
//        return customerRepository.save(customer);
//
//    }
//
//    public Customer updateCustomer(String customerId, CustomerUpdateDTO customerUpdateDTO) {
//        Customer existingCustomer = getCustomerById(customerId);
//
//        // Check if email is being changed and if the new email already exists for another customer
//        if (!existingCustomer.getEmail().equals(customerUpdateDTO.getEmail()) &&
//            customerRepository.existsByEmail(customerUpdateDTO.getEmail())) {
//            throw new DuplicateResourceException("Customer with email " + customerUpdateDTO.getEmail() + " already exists");
//        }
//        if (!existingCustomer.getContactNumber().equals(customerUpdateDTO.getContactNumber()) &&
//                customerRepository.existsByContactNumber(customerUpdateDTO.getContactNumber())) {
//            throw new DuplicateResourceException("Customer with phone number " + customerUpdateDTO.getContactNumber() + " already exists");
//        }
//
//        // Update the customer fields
//        existingCustomer.setCustomerName(customerUpdateDTO.getCustomerName());
//        existingCustomer.setCompanyName(customerUpdateDTO.getCompanyName());
//        existingCustomer.setEmail(customerUpdateDTO.getEmail());
//        existingCustomer.setContactNumber(customerUpdateDTO.getContactNumber());
//        existingCustomer.setAddress(customerUpdateDTO.getAddress());
//        existingCustomer.setLeadId(customerUpdateDTO.getLeadId());
//        existingCustomer.setGst(customerUpdateDTO.getGst());
//
//        // Update address details
//        if (customerUpdateDTO.getAddressDetails() != null) {
//            Customer.AddressDetails addressDetails = Customer.AddressDetails.builder()
//                    .address(customerUpdateDTO.getAddressDetails().getAddress())
//                    .city(customerUpdateDTO.getAddressDetails().getCity())
//                    .state(customerUpdateDTO.getAddressDetails().getState())
//                    .build();
//            existingCustomer.setAddressDetails(addressDetails);
//        } else {
//            existingCustomer.setAddressDetails(null);
//        }
//
//        return customerRepository.save(existingCustomer);
//    }
//
//    public List<Customer> getAllCustomers() {
//        return customerRepository.findAll();
//    }
//
//    public Customer getCustomerById(String customerId) {
//        return customerRepository.findByCustomerId(customerId)
//                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with ID: " + customerId));
//    }
//
//    // New method to get customers by Lead ID
//    public List<Customer> getCustomersByLeadId(String leadId) {
//        return customerRepository.findByLeadId(leadId);
//    }
//
//
//    // New method to get customer by email
//    public Customer getCustomerByEmail(String email) {
//        return customerRepository.findByEmail(email)
//                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with email: " + email));
//    }
//
//    // New method to check if customer exists by email
//    public boolean customerExistsByEmail(String email) {
//        return customerRepository.existsByEmail(email);
//    }
//
//    public CustomerResponse mapToResponse(Customer customer) {
//        return CustomerResponse.builder()
//                .customerId(customer.getCustomerId())
//                .customerName(customer.getCustomerName())
//                .companyName(customer.getCompanyName())
//                .email(customer.getEmail())
//                .contactNumber(customer.getContactNumber())
//                .address(customer.getAddress())
//                .leadId(customer.getLeadId())
//                .addressDetails(customer.getAddressDetails() != null ?
//                    CustomerResponse.AddressDetails.builder()
//                        .address(customer.getAddressDetails().getAddress())
//                        .city(customer.getAddressDetails().getCity())
//                        .state(customer.getAddressDetails().getState())
//                        .build() : null)
//                .build();
//    }
//
//}

package com.medhir.rest.service.accountantModule;

import com.medhir.rest.dto.accountantModule.CustomerCreateDTO;
import com.medhir.rest.dto.accountantModule.CustomerResponse;
import com.medhir.rest.dto.accountantModule.CustomerUpdateDTO;
import com.medhir.rest.exception.DuplicateResourceException;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.model.accountantModule.Customer;
import com.medhir.rest.repository.accountantModule.CustomerRepository;
import com.medhir.rest.utils.SnowflakeIdGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;

    @Autowired
    private SnowflakeIdGenerator snowflakeIdGenerator;

    public Customer createCustomerFromDTO(CustomerCreateDTO customerDTO, String companyId) {
        // Check if email exists for this company
        Optional<Customer> existingByEmail = customerRepository.findByEmail(customerDTO.getEmail());
        if (existingByEmail.isPresent() && companyId.equals(existingByEmail.get().getCompanyId())) {
            throw new DuplicateResourceException("Customer with email " + customerDTO.getEmail() + " already exists in company " + companyId);
        }
        // Check if phone number exists for this company
        Optional<Customer> existingByContact = customerRepository.findByContactNumber(customerDTO.getContactNumber());
        if (existingByContact.isPresent() && companyId.equals(existingByContact.get().getCompanyId())) {
            throw new DuplicateResourceException("Customer with phone number " + customerDTO.getContactNumber() + " already exists in company " + companyId);
        }

        Customer customer = Customer.builder()
                .customerId("CUS-" + snowflakeIdGenerator.nextId())
                .companyId(companyId)
                .customerName(customerDTO.getCustomerName())
                .companyName(customerDTO.getCompanyName())
                .email(customerDTO.getEmail())
                .contactNumber(customerDTO.getContactNumber())
                .address(customerDTO.getAddress())
                .gst(customerDTO.getGst())
                .leadId(customerDTO.getLeadId())
                .addressDetails(customerDTO.getAddressDetails() != null ?
                        Customer.AddressDetails.builder()
                                .address(customerDTO.getAddressDetails().getAddress())
                                .city(customerDTO.getAddressDetails().getCity())
                                .state(customerDTO.getAddressDetails().getState())
                                .build() : null)
                .build();

        return customerRepository.save(customer);
    }

    public Customer updateCustomer(String customerId, CustomerUpdateDTO customerUpdateDTO, String companyId) {
        Customer existingCustomer = getCustomerById(customerId, companyId);

        // Check email uniqueness within company if changed
        if (!existingCustomer.getEmail().equals(customerUpdateDTO.getEmail())) {
            Optional<Customer> emailOwner = customerRepository.findByEmail(customerUpdateDTO.getEmail());
            if (emailOwner.isPresent()
                    && companyId.equals(emailOwner.get().getCompanyId())
                    && !emailOwner.get().getCustomerId().equals(customerId)) {
                throw new DuplicateResourceException("Customer with email " + customerUpdateDTO.getEmail() + " already exists in company " + companyId);
            }
        }

        // Check phone uniqueness within company if changed
        if (!existingCustomer.getContactNumber().equals(customerUpdateDTO.getContactNumber())) {
            Optional<Customer> phoneOwner = customerRepository.findByContactNumber(customerUpdateDTO.getContactNumber());
            if (phoneOwner.isPresent()
                    && companyId.equals(phoneOwner.get().getCompanyId())
                    && !phoneOwner.get().getCustomerId().equals(customerId)) {
                throw new DuplicateResourceException("Customer with phone number " + customerUpdateDTO.getContactNumber() + " already exists in company " + companyId);
            }
        }

        existingCustomer.setCustomerName(customerUpdateDTO.getCustomerName());
        existingCustomer.setCompanyName(customerUpdateDTO.getCompanyName());
        existingCustomer.setEmail(customerUpdateDTO.getEmail());
        existingCustomer.setContactNumber(customerUpdateDTO.getContactNumber());
        existingCustomer.setAddress(customerUpdateDTO.getAddress());
        existingCustomer.setLeadId(customerUpdateDTO.getLeadId());
        existingCustomer.setGst(customerUpdateDTO.getGst());

        if (customerUpdateDTO.getAddressDetails() != null) {
            Customer.AddressDetails addressDetails = Customer.AddressDetails.builder()
                    .address(customerUpdateDTO.getAddressDetails().getAddress())
                    .city(customerUpdateDTO.getAddressDetails().getCity())
                    .state(customerUpdateDTO.getAddressDetails().getState())
                    .build();
            existingCustomer.setAddressDetails(addressDetails);
        } else {
            existingCustomer.setAddressDetails(null);
        }

        return customerRepository.save(existingCustomer);
    }

    public List<Customer> getAllCustomers(String companyId) {
        List<Customer> allCustomers = customerRepository.findAll();
        return allCustomers.stream()
                .filter(customer -> companyId.equals(customer.getCompanyId()))
                .collect(Collectors.toList());
    }

    public Customer getCustomerById(String customerId, String companyId) {
        Optional<Customer> customerOpt = customerRepository.findByCustomerId(customerId);
        if (customerOpt.isEmpty() || !companyId.equals(customerOpt.get().getCompanyId())) {
            throw new ResourceNotFoundException("Customer not found with ID: " + customerId + " in company " + companyId);
        }
        return customerOpt.get();
    }

    public List<Customer> getCustomersByLeadId(String leadId, String companyId) {
        List<Customer> customersByLead = customerRepository.findByLeadId(leadId);
        return customersByLead.stream()
                .filter(customer -> companyId.equals(customer.getCompanyId()))
                .collect(Collectors.toList());
    }


    public boolean customerExistsByEmail(String email, String companyId) {
        Optional<Customer> customerOpt = customerRepository.findByEmail(email);
        return customerOpt.isPresent() && companyId.equals(customerOpt.get().getCompanyId());
    }

    public CustomerResponse mapToResponse(Customer customer) {
        return CustomerResponse.builder()
                .customerId(customer.getCustomerId())
                .companyId(customer.getCompanyId())
                .customerName(customer.getCustomerName())
                .companyName(customer.getCompanyName())
                .email(customer.getEmail())
                .contactNumber(customer.getContactNumber())
                .address(customer.getAddress())
                .leadId(customer.getLeadId())
                .addressDetails(customer.getAddressDetails() != null ?
                        CustomerResponse.AddressDetails.builder()
                                .address(customer.getAddressDetails().getAddress())
                                .city(customer.getAddressDetails().getCity())
                                .state(customer.getAddressDetails().getState())
                                .build() : null)
                .build();
    }

}

