package com.example.cc.adapter.out.persistence;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ConversionRateHistoricJpaRepository
  extends JpaRepository<ConversionRateHistoricEntity, ConversionRateHistoricId> {

  @Query("select max(r.id.rateDate) from ConversionRateHistoricEntity r where r.id.rateDate <= :date")
  Optional<LocalDate> findLatestRateDateOnOrBefore(@Param("date") LocalDate date);

  List<ConversionRateHistoricEntity> findByIdRateDate(LocalDate rateDate);
}
