package ee.taltech.iti0302.backend.repository.transaction;

import ee.taltech.iti0302.backend.dto.contact.ContactDto;
import ee.taltech.iti0302.backend.dto.transaction.TransactionSummaryDto;
import ee.taltech.iti0302.backend.entity.transaction.Transaction;
import ee.taltech.iti0302.backend.entity.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;

import java.time.OffsetDateTime;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    @Query("""
    select t
    from Transaction t
    join fetch t.sender
    join fetch t.recipient
    where t.sender = :user or t.recipient = :user
    order by t.createdAt desc
    """)
    List<Transaction> findAllWithUsersFor(@Param("user") User user);

    @Query("""
      select new ee.taltech.iti0302.backend.dto.transaction.TransactionSummaryDto(
        coalesce(sum(case when t.sender = :user then t.amount else cast(0 as bigdecimal) end), cast(0 as bigdecimal)),
        coalesce(sum(case when t.recipient = :user then t.amount else cast(0 as bigdecimal) end), cast(0 as bigdecimal)),
        coalesce(sum(case when t.recipient = :user then t.amount else cast(0 as bigdecimal) end), cast(0 as bigdecimal))
          - coalesce(sum(case when t.sender = :user then t.amount else cast(0 as bigdecimal) end), cast(0 as bigdecimal))
      )
      from Transaction t
      where t.createdAt >= :from and t.createdAt <:to
    """)
    TransactionSummaryDto summarizeFor(
            @Param("user") User user,
            @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to
    );

    @Query("""
        select new ee.taltech.iti0302.backend.dto.contact.ContactDto(
            r.accountNumber,
            r.fullName,
            max(t.createdAt),
            count(t),
            coalesce(sum(cast(t.amount as bigdecimal)), cast(0 as bigdecimal))
            )
            from Transaction t
            join t.recipient r
            where t.sender = :user
            group by r.accountNumber, r.fullName
            order by max(t.createdAt) desc
    """)
    List<ContactDto> findContactsForSender(@Param("user") ee.taltech.iti0302.backend.entity.user.User user, Pageable pageable);
}
