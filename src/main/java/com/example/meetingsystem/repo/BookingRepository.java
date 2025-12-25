package com.example.meetingsystem.repo;

import com.example.meetingsystem.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query; // 👈 补上了这个
import org.springframework.data.repository.query.Param; // 👈 补上了这个(为了防止参数报错)
import java.time.LocalDateTime; // 👈 补上了这个
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    // 用户查自己的预定
    List<Booking> findByUserId(Long userId);

    // 查时间冲突的自定义 SQL
    // 注意：为了稳妥，我在参数前加了 @Param，防止报错说找不到参数名
    @Query("SELECT count(b) FROM Booking b WHERE b.room.id = :roomId AND b.endTime > :start AND b.startTime < :end")
    int countOverlappingBookings(@Param("roomId") Long roomId,
                                 @Param("start") LocalDateTime start,
                                 @Param("end") LocalDateTime end);
}
