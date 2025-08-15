// DashboardService.java
package com.medhir.rest.service.sales;

import com.medhir.rest.dto.sales.*;
import com.medhir.rest.model.sales.PipelineStage;
import com.medhir.rest.model.sales.FormType;
import com.medhir.rest.repository.sales.KanbanLeadProjection;
import com.medhir.rest.repository.sales.LeadRepository;
import com.medhir.rest.repository.sales.PipelineStageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    @Autowired
    private LeadRepository leadRepository;

    @Autowired
    private PipelineStageRepository pipelineStageRepository;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // Company Dashboard: /dashboard/{companyId}
    public Map<String, Object> getCompanyDashboard(String companyId) {
        System.out.println("=== Company Dashboard Request ===");
        System.out.println("companyId: " + companyId);

        // 1) Fetch all leads for the company
        List<KanbanLeadProjection> projections = leadRepository.findByCompanyId(companyId, KanbanLeadProjection.class);
        if (projections == null) {
            projections = Collections.emptyList();
        }
        System.out.println("Total company leads found: " + projections.size());

        // 2) Get converted stages
        Set<String> convertedStageIds = getConvertedStageIds();

        // 3) Calculate company-level metrics (aggregated from all sales reps)
        CompanyDashboardDTO companyMetrics = calculateCompanyMetrics(projections, convertedStageIds);

        // 4) Calculate individual employee performance
        List<EmployeePerformanceDTO> employees = calculateEmployeePerformance(projections, convertedStageIds);
        companyMetrics.setEmployees(employees);

        // 5) Return as Map with companyId as key
        Map<String, Object> result = new HashMap<>();
        result.put(companyId, companyMetrics);
        return result;
    }

    // Sales Rep Dashboard: /dashboard/{companyId}?salesRep=xxx
    public Map<String, Object> getSalesRepDashboard(String companyId, String salesRep) {
        System.out.println("=== Sales Rep Dashboard Request ===");
        System.out.println("companyId: " + companyId);
        System.out.println("salesRep: " + salesRep);

        // 1) Fetch leads for specific sales rep
        List<KanbanLeadProjection> projections = leadRepository.findByCompanyIdAndSalesRep(companyId, salesRep, KanbanLeadProjection.class);
        if (projections == null) {
            projections = Collections.emptyList();
        }
        System.out.println("Sales rep leads found: " + projections.size());

        // 2) Get converted stages
        Set<String> convertedStageIds = getConvertedStageIds();

        // 3) Calculate metrics for this sales rep
        SalesRepMetricsDTO repMetrics = calculateMetricsForSalesRep(projections, convertedStageIds);

        // 4) Return as Map with salesRep as key
        Map<String, Object> result = new HashMap<>();
        result.put(salesRep, repMetrics);
        return result;
    }

    private CompanyDashboardDTO calculateCompanyMetrics(List<KanbanLeadProjection> allLeads,
                                                        Set<String> convertedStageIds) {
        Set<String> lostStageIds = getLostStageIds();

        // Filter converted leads for entire company
        List<KanbanLeadProjection> convertedLeads = allLeads.stream()
                .filter(lead -> convertedStageIds.contains(lead.getStageId()))
                .collect(Collectors.toList());

        System.out.println("Company total leads: " + allLeads.size());
        System.out.println("Company converted leads: " + convertedLeads.size());

        // Calculate company-level aggregated metrics
        String avgDurationTime = calculateAvgDurationTime(allLeads, convertedStageIds, lostStageIds); // Placeholder
        String conversionRate = calculateConversionRate(allLeads, convertedLeads);
        Double avgDealValue = calculateAvgDealValue(convertedLeads);
        String avgSalesCycle = calculateAvgSalesCycle(convertedLeads);
        Double revenueWon = calculateRevenueWon(convertedLeads);
        Integer dealsWon = convertedLeads.size();
        List<PipelineStageDTO> salesPipelineFunnel = calculateCompanyPipelineFunnel(allLeads);

        return new CompanyDashboardDTO(
                avgDurationTime,
                conversionRate,
                avgDealValue,
                avgSalesCycle,
                revenueWon,
                dealsWon,
                salesPipelineFunnel,
                new ArrayList<>() // employees will be set separately
        );
    }

    private List<EmployeePerformanceDTO> calculateEmployeePerformance(List<KanbanLeadProjection> allLeads,
                                                                      Set<String> convertedStageIds) {

        // Group leads by sales rep
        Map<String, List<KanbanLeadProjection>> leadsBySalesRep = allLeads.stream()
                .filter(lead -> lead.getSalesRep() != null && !lead.getSalesRep().trim().isEmpty())
                .collect(Collectors.groupingBy(KanbanLeadProjection::getSalesRep));

        System.out.println("Sales reps in company: " + leadsBySalesRep.keySet());

        // Calculate performance for each employee
        return leadsBySalesRep.entrySet().stream()
                .map(entry -> {
                    String salesRep = entry.getKey();
                    List<KanbanLeadProjection> repLeads = entry.getValue();

                    // Get converted leads for this rep
                    List<KanbanLeadProjection> repConvertedLeads = repLeads.stream()
                            .filter(lead -> convertedStageIds.contains(lead.getStageId()))
                            .collect(Collectors.toList());

                    // Count converted deals for this rep
                    int dealsWon = repConvertedLeads.size();
                    // Calculate revenue won for this rep (sum of finalQuotation)
                    Double revenueWon = repConvertedLeads.stream()
                            .map(KanbanLeadProjection::getFinalQuotation)
                            .filter(Objects::nonNull)
                            .mapToDouble(Float::doubleValue)
                            .sum();

                    // Calculate avg deal value for this rep
                    Double avgDealValue = repLeads.stream()
                            .filter(lead -> convertedStageIds.contains(lead.getStageId()))
                            .map(KanbanLeadProjection::getFinalQuotation)
                            .filter(Objects::nonNull)
                            .filter(value -> value > 0)
                            .mapToDouble(Float::doubleValue)
                            .average()
                            .orElse(0.0);

                    System.out.println("Employee " + salesRep + ": " + dealsWon + " deals,revenue:" + revenueWon + " ,avg value: " + avgDealValue);

                    return new EmployeePerformanceDTO(salesRep, dealsWon, avgDealValue,revenueWon);
                })
                .sorted((a, b) -> Double.compare(b.getRevenueWon(), a.getRevenueWon())) // Sort by deals won desc
                .collect(Collectors.toList());
    }

    private SalesRepMetricsDTO calculateMetricsForSalesRep(List<KanbanLeadProjection> repLeads,
                                                           Set<String> convertedStageIds) {
        Set<String> lostStageIds = getLostStageIds();

        // Filter converted leads for this sales rep
        List<KanbanLeadProjection> convertedLeads = repLeads.stream()
                .filter(lead -> convertedStageIds.contains(lead.getStageId()))
                .collect(Collectors.toList());

        System.out.println("Rep converted leads: " + convertedLeads.size());

        // Calculate metrics
        String avgDurationTime = calculateAvgDurationTime(repLeads, convertedStageIds, lostStageIds); // Placeholder
        String conversionRate = calculateConversionRate(repLeads, convertedLeads);
        Double avgDealValue = calculateAvgDealValue(convertedLeads);
        String avgSalesCycle = calculateAvgSalesCycle(convertedLeads);
        Double revenueWon = calculateRevenueWon(convertedLeads);
        Integer dealsWon = convertedLeads.size();
        List<PipelineStageDTO> salesPipelineFunnel = calculatePipelineFunnel(repLeads);

        return new SalesRepMetricsDTO(
                avgDurationTime,
                conversionRate,
                avgDealValue,
                avgSalesCycle,
                revenueWon,
                dealsWon,
                salesPipelineFunnel
        );
    }

    // Company pipeline funnel (all leads in company)
    private List<PipelineStageDTO> calculateCompanyPipelineFunnel(List<KanbanLeadProjection> allLeads) {
        // Get all stages
        List<PipelineStage> allStages = Optional.ofNullable(pipelineStageRepository.findAll())
                .orElse(Collections.emptyList());

        // Count leads by stage for entire company
        Map<String, Long> leadCountByStage = allLeads.stream()
                .filter(lead -> lead.getStageId() != null)
                .collect(Collectors.groupingBy(
                        KanbanLeadProjection::getStageId,
                        Collectors.counting()
                ));

        System.out.println("Company lead count by stage: " + leadCountByStage);

        // Build funnel with ALL stages
        return allStages.stream()
                .sorted(Comparator.comparing(PipelineStage::getOrderIndex))
                .map(stage -> {
                    String stageName = stage.getName();
                    Integer count = leadCountByStage.getOrDefault(stage.getStageId(), 0L).intValue();
                    return new PipelineStageDTO(stageName, count);
                })
                .collect(Collectors.toList());
    }

    // Individual rep pipeline funnel
    private List<PipelineStageDTO> calculatePipelineFunnel(List<KanbanLeadProjection> repLeads) {
        // Get all stages
        List<PipelineStage> allStages = Optional.ofNullable(pipelineStageRepository.findAll())
                .orElse(Collections.emptyList());

        // Count leads by stage for this sales rep
        Map<String, Long> leadCountByStage = repLeads.stream()
                .filter(lead -> lead.getStageId() != null)
                .collect(Collectors.groupingBy(
                        KanbanLeadProjection::getStageId,
                        Collectors.counting()
                ));

        // Build funnel with ALL stages
        return allStages.stream()
                .sorted(Comparator.comparing(PipelineStage::getOrderIndex))
                .map(stage -> {
                    String stageName = stage.getName();
                    Integer count = leadCountByStage.getOrDefault(stage.getStageId(), 0L).intValue();
                    return new PipelineStageDTO(stageName, count);
                })
                .collect(Collectors.toList());
    }

    // Conversion Rate = (Converted Leads / Total Leads) * 100
    private String calculateConversionRate(List<KanbanLeadProjection> allLeads,
                                           List<KanbanLeadProjection> convertedLeads) {
        if (allLeads.isEmpty()) {
            return "0%";
        }

        double rate = (double) convertedLeads.size() / allLeads.size() * 100;
        System.out.println("Conversion Rate: " + convertedLeads.size() + "/" + allLeads.size() + " = " + rate + "%");
        return String.format("%.0f%%", rate);
    }

    // Avg Deal Value = Sum(finalQuotation) / Count(converted leads)
    private Double calculateAvgDealValue(List<KanbanLeadProjection> convertedLeads) {
        List<Float> dealValues = convertedLeads.stream()
                .map(KanbanLeadProjection::getFinalQuotation)
                .filter(Objects::nonNull)
                .filter(value -> value > 0)
                .collect(Collectors.toList());

        if (dealValues.isEmpty()) {
            System.out.println("Avg Deal Value: 0 (no valid finalQuotation values)");
            return 0.0;
        }

        double avgValue = dealValues.stream().mapToDouble(Float::doubleValue).average().orElse(0.0);
        System.out.println("Avg Deal Value: " + avgValue + " (from " + dealValues.size() + " deals)");
        return avgValue;
    }

    // Avg Sales Cycle = Sum(paymentDate - dateOfCreation) / Count
    private String calculateAvgSalesCycle(List<KanbanLeadProjection> convertedLeads) {
        List<Long> salesCycles = convertedLeads.stream()
                .filter(lead -> lead.getDateOfCreation() != null && lead.getPaymentDate() != null)
                .map(lead -> {
                    try {
                        LocalDate creationDate = LocalDate.parse(lead.getDateOfCreation(), DATE_FORMATTER);
                        LocalDate paymentDate = LocalDate.parse(lead.getPaymentDate(), DATE_FORMATTER);
                        long days = ChronoUnit.DAYS.between(creationDate, paymentDate);
                        return days >= 0 ? days : null;
                    } catch (Exception e) {
                        System.err.println("Error parsing dates for lead: " + lead.getLeadId());
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        if (salesCycles.isEmpty()) {
            return "0 months";
        }

        double avgDays = salesCycles.stream().mapToLong(Long::longValue).average().orElse(0.0);
        double avgMonths = avgDays / 30.0;
        return String.format("%.1f months", avgMonths);
    }

    // Add the missing calculateRevenueWon method:
    private Double calculateRevenueWon(List<KanbanLeadProjection> convertedLeads) {
        double revenue = convertedLeads.stream()
                .map(KanbanLeadProjection::getFinalQuotation)
                .filter(Objects::nonNull)
                .mapToDouble(Float::doubleValue)
                .sum();

        System.out.println("Revenue Won: " + revenue);
        return revenue;
    }

    private Set<String> getConvertedStageIds() {
        List<PipelineStage> allStages = Optional.ofNullable(pipelineStageRepository.findAll())
                .orElse(Collections.emptyList());

        Set<String> convertedIds = allStages.stream()
                .filter(stage -> FormType.CONVERTED.equals(stage.getFormType()))
                .map(PipelineStage::getStageId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        System.out.println("Found converted stage IDs: " + convertedIds);
        return convertedIds;
    }
    private Set<String> getLostStageIds() {
        List<PipelineStage> allStages = Optional.ofNullable(pipelineStageRepository.findAll())
                .orElse(Collections.emptyList());

        Set<String> lostIds = allStages.stream()
                .filter(stage -> FormType.LOST.equals(stage.getFormType()))
                .map(PipelineStage::getStageId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        System.out.println("Found lost stage IDs: " + lostIds);
        return lostIds;
    }
    // Updated calculateAvgDurationTime method
    private String calculateAvgDurationTime(List<KanbanLeadProjection> allLeads,
                                            Set<String> convertedStageIds,
                                            Set<String> lostStageIds) {

        List<Long> durations = new ArrayList<>();

        // Add CONVERTED lead durations (paymentDate - dateOfCreation)
        allLeads.stream()
                .filter(lead -> convertedStageIds.contains(lead.getStageId()))
                .filter(lead -> lead.getDateOfCreation() != null && lead.getPaymentDate() != null)
                .forEach(lead -> {
                    try {
                        LocalDate creationDate = LocalDate.parse(lead.getDateOfCreation(), DATE_FORMATTER);
                        LocalDate paymentDate = LocalDate.parse(lead.getPaymentDate(), DATE_FORMATTER);
                        long days = ChronoUnit.DAYS.between(creationDate, paymentDate);
                        if (days >= 0) {
                            durations.add(days);
                            System.out.println("Converted lead " + lead.getLeadId() + ": " + days + " days");
                        }
                    } catch (Exception e) {
                        System.err.println("Error parsing converted dates for lead: " + lead.getLeadId());
                    }
                });

        // Add LOST lead durations (dateOfLost - dateOfCreation)
        allLeads.stream()
                .filter(lead -> lostStageIds.contains(lead.getStageId()))
                .filter(lead -> lead.getDateOfCreation() != null && lead.getDateOfLost() != null)
                .forEach(lead -> {
                    try {
                        LocalDate creationDate = LocalDate.parse(lead.getDateOfCreation(), DATE_FORMATTER);
                        LocalDate lostDate = LocalDate.parse(lead.getDateOfLost(), DATE_FORMATTER);
                        long days = ChronoUnit.DAYS.between(creationDate, lostDate);
                        if (days >= 0) {
                            durations.add(days);
                            System.out.println("Lost lead " + lead.getLeadId() + ": " + days + " days");
                        }
                    } catch (Exception e) {
                        System.err.println("Error parsing lost dates for lead: " + lead.getLeadId());
                    }
                });

        if (durations.isEmpty()) {
            System.out.println("Avg Duration Time: 0 months (no valid durations)");
            return "0 months";
        }

        double avgDays = durations.stream().mapToLong(Long::longValue).average().orElse(0.0);
        double avgMonths = avgDays / 30.0;

        System.out.println("Avg Duration Time: " + avgMonths + " months (from " + durations.size() + " leads)");
        return String.format("%.1f months", avgMonths);
    }
}