package com.example.lifeassistant.module.bill.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.lifeassistant.module.bill.entity.Bill;
import com.example.lifeassistant.module.bill.vo.CategorySummaryVO;
import com.example.lifeassistant.module.bill.vo.MonthlySummaryVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

public interface BillMapper extends BaseMapper<Bill> {

    @Select({
            "SELECT",
            "  COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amount ELSE 0 END), 0) AS totalExpense,",
            "  COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount ELSE 0 END), 0) AS totalIncome",
            "FROM bill",
            "WHERE user_id = #{userId}",
            "  AND is_deleted = 0",
            "  AND bill_date >= #{startDate}",
            "  AND bill_date < #{endDate}"
    })
    MonthlySummaryVO selectMonthlySummary(@Param("userId") Long userId,
                                          @Param("startDate") LocalDate startDate,
                                          @Param("endDate") LocalDate endDate);

    @Select({
            "SELECT category, COALESCE(SUM(amount), 0) AS totalAmount",
            "FROM bill",
            "WHERE user_id = #{userId}",
            "  AND is_deleted = 0",
            "  AND type = 'EXPENSE'",
            "  AND bill_date >= #{startDate}",
            "  AND bill_date < #{endDate}",
            "GROUP BY category",
            "ORDER BY totalAmount DESC"
    })
    List<CategorySummaryVO> selectCategorySummary(@Param("userId") Long userId,
                                                  @Param("startDate") LocalDate startDate,
                                                  @Param("endDate") LocalDate endDate);
}
