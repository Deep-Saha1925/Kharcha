package com.kharcha.kharcha.report;

import com.kharcha.kharcha.expense.Expense;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface ReportRepository extends Repository<Expense, Long> {

    interface Bucket {
        String getBucket();
        Long getTotal();
    }

    /** Groups a user's expenses into buckets formatted by `fmt` ('YYYY-MM-DD' or 'YYYY-MM'). */
    @Query(value = """
            select to_char(e.spent_at at time zone cast(:zone as text), cast(:fmt as text)) as bucket,
                   cast(sum(e.amount_minor) as bigint) as total
            from expenses e
            where e.user_id = :userId
              and e.currency = :currency
              and e.spent_at >= :from and e.spent_at < :to
            group by 1
            order by 1
            """, nativeQuery = true)
    List<Bucket> totalsByBucket(@Param("userId") Long userId,
                                @Param("currency") String currency,
                                @Param("from") Instant from,
                                @Param("to") Instant to,
                                @Param("zone") String zone,
                                @Param("fmt") String fmt);
}