package com.medhir.rest.service.payroll;

import com.medhir.rest.dto.payroll.PayrollRequestDTO;
import com.medhir.rest.dto.payroll.PayrollResponseDTO;
import com.medhir.rest.mapper.payroll.PayrollMapper;
import com.medhir.rest.model.payroll.PayrollModel;
import com.medhir.rest.repository.payroll.PayrollRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PayrollServiceImpl implements PayrollService {

    private final PayrollRepository payrollRepository;
    private final PayrollMapper payrollMapper;

    @Override
    public void generatePayroll(PayrollRequestDTO requestDTO) {
        for (String employeeId : requestDTO.getEmployeeIds()) {
            // TODO: Fetch attendance and salary data here

            PayrollModel model = PayrollModel.builder()
                .id("payroll_" + employeeId + "_" + requestDTO.getMonth() + "_" + requestDTO.getYear())
                .companyId(requestDTO.getCompanyId())
                .employeeId(employeeId)
                .year(requestDTO.getYear())
                .month(requestDTO.getMonth())
                .paidDays(26)
                .monthlyCTC(60000)
                .basic(24000)
                .hra(12000)
                .employerPF(2880)
                .employeePF(2880)
                .otherAllowances(19360)
                .thisMonthSalary(52000)
                .phoneReimbursement(1000)
                .fuelReimbursement(2000)
                .arrears(1500)
                .professionalTax(200)
                .employerPFDeduction(2880)
                .employeePFDeduction(2880)
                .advanceAdjusted(0)
                .otherDeductions(300)
                .netPay(50240)
                .build();

            payrollRepository.save(model);
        }
    }

    @Override
    public List<PayrollResponseDTO> getPayrolls(String companyId, int year, int month, List<String> employeeIds) {
        List<PayrollModel> models = payrollRepository
            .findByCompanyIdAndYearAndMonthAndEmployeeIdIn(companyId, year, month, employeeIds);

        return models.stream()
            .map(payrollMapper::toDTO)
            .collect(Collectors.toList());
    }
}
