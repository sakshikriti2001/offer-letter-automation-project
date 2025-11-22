package com.oit.skillportal.utility;

import com.google.gson.Gson;
import com.oit.skillportal.constants.PasswordConstants;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

@Builder
@AllArgsConstructor
@ToString
@Slf4j
@Data
public class SalaryCalculator {

    private int basicPerMonth;
    private int basicPerAnnum;
    private int hraPerMonth;
    private int hraPerAnnum;
    private int telephoneAllowancePerMonth;
    private int telephoneAllowancePerAnnum;
    private int leaveTravelAllowancePerMonth;
    private int leaveTravelAllowancePerAnnum;
    private int empsContMedicalInsurancePerMonth;
    private int empsContMedicalInsurancePerAnnum;
    private int otherAllowancesPerMonth;
    private int otherAllowancesPerAnnum;
    private int grossCompensationPerMonth;
    private int grossCompensationPerAnnum;
    private int gratuityPerAnnum;
    private int totalCtcPerAnnum;
    private int annualFCTC;
    private int employeesPfPerMonth;
    private int employeesPfPerAnnum;
    private int esiPerMonth;
    private int esiPerAnnum;
    private int childEduAllowancePerMonth;
    private int childEduAllowancePerAnnum;
    private int childHostelAllowancePerMonth;
    private int childHostelAllowancePerAnnum;
    private int npsPerMonth;
    private int npsPerAnnum;
    private int foodCardPerMonth;
    private int foodCardPerAnnum;
    private int pliPerAnnum;
    private int subTotalPerYear;

    public static SalaryCalculator salaryCalculator(String encryptedSalary) {
        String encKey = PasswordConstants.ENCRYPTION_KEY.getName();
        String decryptedSalary = JwtUtil.decrypt(encryptedSalary, encKey);
        SalaryCalculator calculator = null;

        if (StringUtils.hasLength(decryptedSalary)) {
            Gson gson = new Gson();
            Map<String, Object> salaryData = gson.fromJson(decryptedSalary, Map.class);
            if (salaryData == null || salaryData.isEmpty()) {
                throw new IllegalArgumentException("Decrypted salary data is empty or invalid.");
            }

            try {
                int ctc = parseIntSafe(getRequiredKey(salaryData, "ctc"), "ctc");
                int pli = parseIntSafe(getRequiredKey(salaryData, "pli"), "pli");
                int noOfChildren = parseIntSafe(getRequiredKey(salaryData, "children"), "children");
                int empMedicalInsurance = parseIntSafe(getRequiredKey(salaryData, "medical_insurance"), "medical_insurance");
                String pfWanted = getRequiredKey(salaryData, "pf");          // "Y"/"N"
                String pfMax = getRequiredKey(salaryData, "pf_max");          // "Y" => no 1800 cap
                String foodCard = getRequiredKey(salaryData, "food_card");    // "Y"/"N"
                String location = getRequiredKey(salaryData, "location");

                int medicalInsurancePerYear = calculatePremium(empMedicalInsurance);

                // ---------- Solve for monthly Gross (TGC) with gratuity feedback ----------
                int tgc = 0;
                int prevTgc;
                do {
                    prevTgc = tgc;
                    int basicForGuess = roundToInt(tgc * 0.5);
                    int gratuityYearGuess = roundToInt((15.0 / 26.0) * basicForGuess);
                    tgc = (int) Math.ceil((ctc - pli - gratuityYearGuess) / 12.0);
                } while (tgc != prevTgc);

                // ---------- Fixed components from TGC ----------
                int basicPerMonth = roundToInt(tgc * 0.5);
                //nps 10 %  add line
                int npsPerMonth = 0;
                int npsPerYear = 0;
                String nps = getRequiredKey(salaryData, "nps");

                if(nps.equals("Y")){
                   npsPerMonth = roundToInt(basicPerMonth * 0.10);
                   npsPerYear = npsPerMonth * 12;
              }
              else{
                     npsPerMonth = 0;
                     npsPerYear = 0;
              }

                int hraPerMonth = (location.equalsIgnoreCase("Jaipur"))
                        ? (int) Math.ceil(0.4 * basicPerMonth)
                        : (int) Math.ceil(0.5 * basicPerMonth);
                int gratuityPerYear = roundToInt((15.0 / 26.0) * basicPerMonth);

                int foodCardPerMonth = foodCard.equalsIgnoreCase("Y") ? 2640 : 0;
                int medicalInsurancePerMonth = roundToInt(medicalInsurancePerYear / 12.0);

                int otherAllowancesPerMonth = 0;
                int pfPerMonth = 0;
                int esiPerMonth = 0;
                int telephoneAllowancePerMonth = 0;
                int childEduAllowancePerMonth = 0;
                int childHostelAllowancePerMonth = 0;
                int ltaPerMonth = 0;

                final int childEduCap = 100 * Math.min(2, noOfChildren);
                final int childHostelCap = 300 * Math.min(2, noOfChildren);

                for (int iter = 0; iter < 200; iter++) {
                    int prevOA = otherAllowancesPerMonth;
                    int prevPF = pfPerMonth;
                    int prevESI = esiPerMonth;
                    int prevTA = telephoneAllowancePerMonth;
                    int prevCEA = childEduAllowancePerMonth;
                    int prevCHA = childHostelAllowancePerMonth;
                    int prevLTA = ltaPerMonth;

                    // PF calculation
                    if (pfWanted.equalsIgnoreCase("Y")) {
                        pfPerMonth = roundToInt(0.12 * (basicPerMonth + otherAllowancesPerMonth));
                        if (pfMax.equalsIgnoreCase("N")) pfPerMonth = Math.min(pfPerMonth, 1800);
                    } else {
                        pfPerMonth = 0;
                    }

                    // ESI calculation
                    if ((tgc - pfPerMonth) > 21000) {
                        esiPerMonth = 0;
                    } else {
                        esiPerMonth = roundToInt(Math.ceil(0.0325 * (basicPerMonth + hraPerMonth + otherAllowancesPerMonth)));
                    }

                    // TA calculation
                    telephoneAllowancePerMonth =
                            (tgc - (basicPerMonth + hraPerMonth + ltaPerMonth + childEduAllowancePerMonth +
                                    childHostelAllowancePerMonth + pfPerMonth + esiPerMonth + npsPerMonth +
                                    medicalInsurancePerMonth + foodCardPerMonth)) > 1500 ? 1500 : 0;

                    // CEA calculation
                    childEduAllowancePerMonth =
                            (tgc - (hraPerMonth + telephoneAllowancePerMonth + ltaPerMonth + esiPerMonth +
                                    pfPerMonth + medicalInsurancePerMonth + basicPerMonth + npsPerMonth +
                                    foodCardPerMonth)) > childEduCap ? childEduCap : 0;

                    // CHA calculation
                    childHostelAllowancePerMonth =
                            (tgc - (telephoneAllowancePerMonth + hraPerMonth + ltaPerMonth + pfPerMonth
                                    + esiPerMonth + medicalInsurancePerMonth + basicPerMonth + childEduAllowancePerMonth
                                    + npsPerMonth + foodCardPerMonth)) > childHostelCap ? childHostelCap : 0;

                    // LTA calculation
                    int ltaBase = tgc - (basicPerMonth + hraPerMonth + telephoneAllowancePerMonth +
                            childEduAllowancePerMonth + childHostelAllowancePerMonth + pfPerMonth +
                            esiPerMonth + medicalInsurancePerMonth + npsPerMonth + foodCardPerMonth);
                    if (ltaBase > 6250)       ltaPerMonth = 6250;
                    else if (ltaBase > 5000)  ltaPerMonth = 5000;
                    else if (ltaBase > 2500)  ltaPerMonth = 2500;
                    else                      ltaPerMonth = 0;

                    // Other Allowances calculation
                    int sumComp = basicPerMonth + hraPerMonth + telephoneAllowancePerMonth + childEduAllowancePerMonth
                            + childHostelAllowancePerMonth + ltaPerMonth + pfPerMonth + esiPerMonth
                            + medicalInsurancePerMonth + npsPerMonth + foodCardPerMonth;
                    otherAllowancesPerMonth = roundToInt(tgc - sumComp);

                    if (prevOA == otherAllowancesPerMonth &&
                            prevPF == pfPerMonth &&
                            prevESI == esiPerMonth &&
                            prevTA == telephoneAllowancePerMonth &&
                            prevCEA == childEduAllowancePerMonth &&
                            prevCHA == childHostelAllowancePerMonth &&
                            prevLTA == ltaPerMonth) {
                        break;
                    }
                }

                int grossPerYear = tgc * 12;
                int basicPerYear = basicPerMonth * 12;
                int hraPerYear = hraPerMonth * 12;
                int telephoneAllowancePerYear = telephoneAllowancePerMonth * 12;
                int childEduAllowancePerYear = childEduAllowancePerMonth * 12;
                int childHostelAllowancePerYear = childHostelAllowancePerMonth * 12;
                int ltaPerYear = ltaPerMonth * 12;
                int foodCardPerYear = foodCardPerMonth * 12;
                int esiPerYear = esiPerMonth * 12;
                int otherAllowancesPerYear = otherAllowancesPerMonth * 12;
                int pfPerYear = pfPerMonth * 12;

                int annualFixedCTC = ctc - pli;
                int totalCTCPerAnnum = annualFixedCTC + pli;

                calculator = SalaryCalculator.builder()
                        .basicPerMonth(basicPerMonth).basicPerAnnum(basicPerYear)
                        .hraPerMonth(hraPerMonth).hraPerAnnum(hraPerYear)
                        .telephoneAllowancePerMonth(telephoneAllowancePerMonth).telephoneAllowancePerAnnum(telephoneAllowancePerYear)
                        .leaveTravelAllowancePerMonth(ltaPerMonth).leaveTravelAllowancePerAnnum(ltaPerYear)
                        .empsContMedicalInsurancePerMonth(medicalInsurancePerMonth).empsContMedicalInsurancePerAnnum(medicalInsurancePerYear)
                        .otherAllowancesPerMonth(otherAllowancesPerMonth).otherAllowancesPerAnnum(otherAllowancesPerYear)
                        .grossCompensationPerMonth(tgc).grossCompensationPerAnnum(grossPerYear)
                        .gratuityPerAnnum(gratuityPerYear)
                        .annualFCTC(annualFixedCTC)
                        .totalCtcPerAnnum(totalCTCPerAnnum)
                        .employeesPfPerMonth(pfPerMonth).employeesPfPerAnnum(pfPerYear)
                        .esiPerMonth(esiPerMonth).esiPerAnnum(esiPerYear)
                        .childEduAllowancePerMonth(childEduAllowancePerMonth).childEduAllowancePerAnnum(childEduAllowancePerYear)
                        .childHostelAllowancePerMonth(childHostelAllowancePerMonth).childHostelAllowancePerAnnum(childHostelAllowancePerYear)
                        .npsPerMonth(npsPerMonth).npsPerAnnum(npsPerYear)
                        .foodCardPerMonth(foodCardPerMonth).foodCardPerAnnum(foodCardPerYear)
                        .pliPerAnnum(pli)
                        .subTotalPerYear(gratuityPerYear)
                        .build();

            } catch (Exception e) {
                throw new IllegalArgumentException("Invalid salary data format", e);
            }
        }
        return calculator;
    }

    private static int calculatePremium(int cover) {
        switch (cover) {
            case 300000: return 9501;
            case 400000: return 12668;
            case 600000: return 19001;
            case 800000: return 35613;
            default: return 0;
        }
    }

    private static int roundToInt(double value) {
        return new BigDecimal(value).setScale(0, RoundingMode.HALF_UP).intValue();
    }

    private static String getRequiredKey(Map<String, Object> map, String key) {
        if (!map.containsKey(key) || map.get(key) == null) {
            throw new IllegalArgumentException("Missing required key: " + key);
        }
        return map.get(key).toString();
    }

    private static int parseIntSafe(String value, String fieldName) {
        try {
            return (int) Double.parseDouble(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid numeric value for field: " + fieldName + " → '" + value + "'", e);
        }
    }
}