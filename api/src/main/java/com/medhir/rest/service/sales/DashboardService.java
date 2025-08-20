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

    // Legacy method for backward compatibility
    public Map<String, Object> getCompanyDashboard(String companyId) {
        return getCompanyDashboard(companyId, null, null);
    }

    // Legacy method that applies same date filter to both dimensions
    public Map<String, Object> getCompanyDashboard(String companyId, String startDate, String endDate) {
        return getCompanyDashboard(companyId,
                startDate, endDate,  // pipeline dates (creation)
                startDate, endDate); // performance dates (payment)
    }

    // Enhanced method with dual date filtering
    public Map<String, Object> getCompanyDashboard(String companyId,
                                                   String startDateCreated, String endDateCreated,
                                                   String startDateClosed, String endDateClosed) {
        System.out.println("=== Company Dashboard Request ===");
        System.out.println("companyId: " + companyId);
        System.out.println("Pipeline filter - startDate: " + startDateCreated + ", endDate: " + endDateCreated);
        System.out.println("Performance filter - startDate: " + startDateClosed + ", endDate: " + endDateClosed);

        // 1) Fetch pipeline leads (filtered by dateOfCreation)
        List<KanbanLeadProjection> pipelineLeads = fetchPipelineLeads(companyId, startDateCreated, endDateCreated);
        System.out.println("Pipeline leads found: " + pipelineLeads.size());

        // 2) Fetch performance leads (filtered by paymentDate)
        List<KanbanLeadProjection> performanceLeads = fetchPerformanceLeads(companyId, startDateClosed, endDateClosed);
        System.out.println("Performance leads found: " + performanceLeads.size());

        // 3) Get converted stages
        Set<String> convertedStageIds = getConvertedStageIds();
        Set<String> lostStageIds = getLostStageIds();

        // 4) Calculate company-level metrics using appropriate datasets
        CompanyDashboardDTO companyMetrics = calculateCompanyMetrics(
                pipelineLeads,     // for pipeline metrics
                performanceLeads,   // for performance metrics
                convertedStageIds,
                lostStageIds);

        // 5) Calculate individual employee performance using performance leads
        List<EmployeePerformanceDTO> employees = calculateEmployeePerformance(performanceLeads, convertedStageIds);
        companyMetrics.setEmployees(employees);

        // 6) Add date range information
        Map<String, Object> dateRanges = new HashMap<>();
        if (startDateCreated != null || endDateCreated != null) {
            Map<String, String> pipelineDates = new HashMap<>();
            pipelineDates.put("startDate", startDateCreated);
            pipelineDates.put("endDate", endDateCreated);
            dateRanges.put("pipeline", pipelineDates);
        }
        if (startDateClosed != null || endDateClosed != null) {
            Map<String, String> performanceDates = new HashMap<>();
            performanceDates.put("startDate", startDateClosed);
            performanceDates.put("endDate", endDateClosed);
            dateRanges.put("performance", performanceDates);
        }
        if (!dateRanges.isEmpty()) {
            companyMetrics.setDateRanges(dateRanges);
        }

        // 7) Return as Map with companyId as key
        Map<String, Object> result = new HashMap<>();
        result.put(companyId, companyMetrics);
        return result;
    }

    // Legacy method for backward compatibility
    public Map<String, Object> getSalesRepDashboard(String companyId, String salesRep) {
        return getSalesRepDashboard(companyId, salesRep, null, null);
    }

    // Legacy method that applies same date filter to both dimensions
    public Map<String, Object> getSalesRepDashboard(String companyId, String salesRep, String startDate, String endDate) {
        return getSalesRepDashboard(companyId, salesRep,
                startDate, endDate,  // pipeline dates (creation)
                startDate, endDate); // performance dates (payment)
    }

    // Enhanced method with dual date filtering
    public Map<String, Object> getSalesRepDashboard(String companyId, String salesRep,
                                                    String startDateCreated, String endDateCreated,
                                                    String startDateClosed, String endDateClosed) {
        System.out.println("=== Sales Rep Dashboard Request ===");
        System.out.println("companyId: " + companyId);
        System.out.println("salesRep: " + salesRep);
        System.out.println("Pipeline filter - startDate: " + startDateCreated + ", endDate: " + endDateCreated);
        System.out.println("Performance filter - startDate: " + startDateClosed + ", endDate: " + endDateClosed);

        // 1) Fetch pipeline leads (filtered by dateOfCreation)
        List<KanbanLeadProjection> pipelineLeads = fetchPipelineLeadsForSalesRep(
                companyId, salesRep, startDateCreated, endDateCreated);
        System.out.println("Pipeline leads found for sales rep: " + pipelineLeads.size());

        // 2) Fetch performance leads (filtered by paymentDate)
        List<KanbanLeadProjection> performanceLeads = fetchPerformanceLeadsForSalesRep(
                companyId, salesRep, startDateClosed, endDateClosed);
        System.out.println("Performance leads found for sales rep: " + performanceLeads.size());

        // 3) Get converted stages
        Set<String> convertedStageIds = getConvertedStageIds();
        Set<String> lostStageIds = getLostStageIds();

        // 4) Calculate metrics for this sales rep using appropriate datasets
        SalesRepMetricsDTO repMetrics = calculateMetricsForSalesRep(
                pipelineLeads,     // for pipeline metrics
                performanceLeads,   // for performance metrics
                convertedStageIds,
                lostStageIds);

        // 5) Add date range information
        Map<String, Object> dateRanges = new HashMap<>();
        if (startDateCreated != null || endDateCreated != null) {
            Map<String, String> pipelineDates = new HashMap<>();
            pipelineDates.put("startDate", startDateCreated);
            pipelineDates.put("endDate", endDateCreated);
            dateRanges.put("pipeline", pipelineDates);
        }
        if (startDateClosed != null || endDateClosed != null) {
            Map<String, String> performanceDates = new HashMap<>();
            performanceDates.put("startDate", startDateClosed);
            performanceDates.put("endDate", endDateClosed);
            dateRanges.put("performance", performanceDates);
        }
        if (!dateRanges.isEmpty()) {
            repMetrics.setDateRanges(dateRanges);
        }

        // 6) Return as Map with salesRep as key
        Map<String, Object> result = new HashMap<>();
        result.put(salesRep, repMetrics);
        return result;
    }

    // Helper method to fetch pipeline leads (filtered by dateOfCreation)
    private List<KanbanLeadProjection> fetchPipelineLeads(String companyId, String startDate, String endDate) {
        List<KanbanLeadProjection> projections;
        if (startDate != null && endDate != null) {
            projections = leadRepository.findByCompanyIdAndDateOfCreationBetween(
                    companyId, startDate, endDate, KanbanLeadProjection.class);
        } else if (startDate != null) {
            projections = leadRepository.findByCompanyIdAndDateOfCreationGreaterThanEqual(
                    companyId, startDate, KanbanLeadProjection.class);
        } else if (endDate != null) {
            projections = leadRepository.findByCompanyIdAndDateOfCreationLessThanEqual(
                    companyId, endDate, KanbanLeadProjection.class);
        } else {
            projections = leadRepository.findByCompanyId(companyId, KanbanLeadProjection.class);
        }

        if (projections == null) {
            projections = Collections.emptyList();
        }

        // Filter out leads with null/blank dateOfCreation when date filters are applied
        if (startDate != null || endDate != null) {
            projections = projections.stream()
                    .filter(lead -> lead.getDateOfCreation() != null && !lead.getDateOfCreation().trim().isEmpty())
                    .collect(Collectors.toList());
        }

        return projections;
    }

    // Helper method to fetch performance leads (filtered by paymentDate)
    private List<KanbanLeadProjection> fetchPerformanceLeads(String companyId, String startDate, String endDate) {
        List<KanbanLeadProjection> projections;
        if (startDate != null && endDate != null) {
            projections = leadRepository.findByCompanyIdAndPaymentDateBetween(
                    companyId, startDate, endDate, KanbanLeadProjection.class);
        } else if (startDate != null) {
            projections = leadRepository.findByCompanyIdAndPaymentDateGreaterThanEqual(
                    companyId, startDate, KanbanLeadProjection.class);
        } else if (endDate != null) {
            projections = leadRepository.findByCompanyIdAndPaymentDateLessThanEqual(
                    companyId, endDate, KanbanLeadProjection.class);
        } else {
            projections = leadRepository.findByCompanyId(companyId, KanbanLeadProjection.class);
        }

        if (projections == null) {
            projections = Collections.emptyList();
        }

        // Filter out leads with null/blank paymentDate when date filters are applied
        if (startDate != null || endDate != null) {
            projections = projections.stream()
                    .filter(lead -> lead.getPaymentDate() != null && !lead.getPaymentDate().trim().isEmpty())
                    .collect(Collectors.toList());
        }

        return projections;
    }

    // Helper method to fetch pipeline leads for sales rep (filtered by dateOfCreation)
    private List<KanbanLeadProjection> fetchPipelineLeadsForSalesRep(
            String companyId, String salesRep, String startDate, String endDate) {
        List<KanbanLeadProjection> projections;
        if (startDate != null && endDate != null) {
            projections = leadRepository.findByCompanyIdAndSalesRepAndDateOfCreationBetween(
                    companyId, salesRep, startDate, endDate, KanbanLeadProjection.class);
        } else if (startDate != null) {
            projections = leadRepository.findByCompanyIdAndSalesRepAndDateOfCreationGreaterThanEqual(
                    companyId, salesRep, startDate, KanbanLeadProjection.class);
        } else if (endDate != null) {
            projections = leadRepository.findByCompanyIdAndSalesRepAndDateOfCreationLessThanEqual(
                    companyId, salesRep, endDate, KanbanLeadProjection.class);
        } else {
            projections = leadRepository.findByCompanyIdAndSalesRep(companyId, salesRep, KanbanLeadProjection.class);
        }

        if (projections == null) {
            projections = Collections.emptyList();
        }

        // Filter out leads with null/blank dateOfCreation when date filters are applied
        if (startDate != null || endDate != null) {
            projections = projections.stream()
                    .filter(lead -> lead.getDateOfCreation() != null && !lead.getDateOfCreation().trim().isEmpty())
                    .collect(Collectors.toList());
        }

        return projections;
    }

    // Helper method to fetch performance leads for sales rep (filtered by paymentDate)
    private List<KanbanLeadProjection> fetchPerformanceLeadsForSalesRep(
            String companyId, String salesRep, String startDate, String endDate) {
        List<KanbanLeadProjection> projections;
        if (startDate != null && endDate != null) {
            projections = leadRepository.findByCompanyIdAndSalesRepAndPaymentDateBetween(
                    companyId, salesRep, startDate, endDate, KanbanLeadProjection.class);
        } else if (startDate != null) {
            projections = leadRepository.findByCompanyIdAndSalesRepAndPaymentDateGreaterThanEqual(
                    companyId, salesRep, startDate, KanbanLeadProjection.class);
        } else if (endDate != null) {
            projections = leadRepository.findByCompanyIdAndSalesRepAndPaymentDateLessThanEqual(
                    companyId, salesRep, endDate, KanbanLeadProjection.class);
        } else {
            projections = leadRepository.findByCompanyIdAndSalesRep(companyId, salesRep, KanbanLeadProjection.class);
        }

        if (projections == null) {
            projections = Collections.emptyList();
        }

        // Filter out leads with null/blank paymentDate when date filters are applied
        if (startDate != null || endDate != null) {
            projections = projections.stream()
                    .filter(lead -> lead.getPaymentDate() != null && !lead.getPaymentDate().trim().isEmpty())
                    .collect(Collectors.toList());
        }

        return projections;
    }

    private CompanyDashboardDTO calculateCompanyMetrics(List<KanbanLeadProjection> pipelineLeads,
                                                        List<KanbanLeadProjection> performanceLeads,
                                                        Set<String> convertedStageIds,
                                                        Set<String> lostStageIds) {
        // Filter converted leads for entire company from performance dataset
        List<KanbanLeadProjection> convertedPerformanceLeads = performanceLeads.stream()
                .filter(lead -> convertedStageIds.contains(lead.getStageId()))
                .collect(Collectors.toList());

        System.out.println("Pipeline total leads: " + pipelineLeads.size());
        System.out.println("Performance converted leads: " + convertedPerformanceLeads.size());

        // Calculate pipeline metrics using pipeline leads
        String avgDurationTime = calculateAvgDurationTime(pipelineLeads, convertedStageIds, lostStageIds);
        List<PipelineStageDTO> salesPipelineFunnel = calculateCompanyPipelineFunnel(pipelineLeads);

        // Calculate performance metrics using performance leads
        String conversionRate = calculateConversionRate(performanceLeads, convertedPerformanceLeads);
        Double avgDealValue = calculateAvgDealValue(convertedPerformanceLeads);
        String avgSalesCycle = calculateAvgSalesCycle(convertedPerformanceLeads);
        Double revenueWon = calculateRevenueWon(convertedPerformanceLeads);
        Integer dealsWon = convertedPerformanceLeads.size();

        return CompanyDashboardDTO.builder()
                .avgDurationTime(avgDurationTime)
                .conversionRate(conversionRate)
                .avgDealValue(avgDealValue)
                .avgSalesCycle(avgSalesCycle)
                .revenueWon(revenueWon)
                .dealsWon(dealsWon)
                .salesPipelineFunnel(salesPipelineFunnel)
                .employees(new ArrayList<>())
                .build();
    }

    private List<EmployeePerformanceDTO> calculateEmployeePerformance(List<KanbanLeadProjection> performanceLeads,
                                                                      Set<String> convertedStageIds) {
        // Group leads by sales rep
        Map<String, List<KanbanLeadProjection>> leadsBySalesRep = performanceLeads.stream()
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

                    System.out.println("Employee " + salesRep + ": " + dealsWon + " deals, revenue:" + revenueWon + " ,avg value: " + avgDealValue);

                    return new EmployeePerformanceDTO(salesRep, dealsWon, avgDealValue, revenueWon);
                })
                .sorted((a, b) -> Double.compare(b.getRevenueWon(), a.getRevenueWon())) // Sort by revenue won desc
                .collect(Collectors.toList());
    }

    private SalesRepMetricsDTO calculateMetricsForSalesRep(List<KanbanLeadProjection> pipelineLeads,
                                                           List<KanbanLeadProjection> performanceLeads,
                                                           Set<String> convertedStageIds,
                                                           Set<String> lostStageIds) {
        // Filter converted leads for this sales rep from performance dataset
        List<KanbanLeadProjection> convertedPerformanceLeads = performanceLeads.stream()
                .filter(lead -> convertedStageIds.contains(lead.getStageId()))
                .collect(Collectors.toList());

        System.out.println("Pipeline total leads: " + pipelineLeads.size());
        System.out.println("Performance converted leads: " + convertedPerformanceLeads.size());

        // Calculate pipeline metrics using pipeline leads
        String avgDurationTime = calculateAvgDurationTime(pipelineLeads, convertedStageIds, lostStageIds);
        List<PipelineStageDTO> salesPipelineFunnel = calculatePipelineFunnel(pipelineLeads);

        // Calculate performance metrics using performance leads
        String conversionRate = calculateConversionRate(performanceLeads, convertedPerformanceLeads);
        Double avgDealValue = calculateAvgDealValue(convertedPerformanceLeads);
        String avgSalesCycle = calculateAvgSalesCycle(convertedPerformanceLeads);
        Double revenueWon = calculateRevenueWon(convertedPerformanceLeads);
        Integer dealsWon = convertedPerformanceLeads.size();

        return SalesRepMetricsDTO.builder()
                .avgDurationTime(avgDurationTime)
                .conversionRate(conversionRate)
                .avgDealValue(avgDealValue)
                .avgSalesCycle(avgSalesCycle)
                .revenueWon(revenueWon)
                .dealsWon(dealsWon)
                .salesPipelineFunnel(salesPipelineFunnel)
                .build();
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

    // Revenue Won = Sum(finalQuotation) for converted leads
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

    // Duration Time = time from creation to either conversion or loss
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