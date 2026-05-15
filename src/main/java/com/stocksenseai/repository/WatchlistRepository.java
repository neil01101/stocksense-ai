package com.stocksenseai.repository;

import com.stocksenseai.model.AppUser;
import com.stocksenseai.model.WatchlistItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WatchlistRepository extends JpaRepository<WatchlistItem, Long> {

    List<WatchlistItem> findByUserOrderBySymbolAsc(AppUser user);

    Optional<WatchlistItem> findByUserAndSymbol(AppUser user, String symbol);

    boolean existsByUserAndSymbol(AppUser user, String symbol);

    void deleteByUserAndSymbol(AppUser user, String symbol);
}
