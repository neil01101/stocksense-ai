package com.stocksenseai.repository;

import com.stocksenseai.model.AppUser;
import com.stocksenseai.model.PortfolioItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PortfolioRepository extends JpaRepository<PortfolioItem, Long> {

    List<PortfolioItem> findByUserOrderBySymbolAsc(AppUser user);

    Optional<PortfolioItem> findByUserAndSymbol(AppUser user, String symbol);

    boolean existsByUserAndSymbol(AppUser user, String symbol);

    void deleteByUserAndSymbol(AppUser user, String symbol);
}
