package com.stocksenseai.service;

import com.stocksenseai.dto.WatchlistResponse;
import com.stocksenseai.exception.WatchlistException;
import com.stocksenseai.model.AppUser;
import com.stocksenseai.model.WatchlistItem;
import com.stocksenseai.repository.WatchlistRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WatchlistService {

    private final WatchlistRepository watchlistRepository;
    private final CurrentUserService currentUserService;

    public WatchlistService(WatchlistRepository watchlistRepository, CurrentUserService currentUserService) {
        this.watchlistRepository = watchlistRepository;
        this.currentUserService = currentUserService;
    }

    public WatchlistResponse getWatchlist() {
        AppUser user = currentUserService.getCurrentUser();
        return new WatchlistResponse(getSortedSymbols(user), null, "Watchlist loaded successfully.");
    }

    @Transactional
    public WatchlistResponse addSymbol(String symbol) {
        AppUser user = currentUserService.getCurrentUser();
        String cleanSymbol = validateSymbol(symbol);

        if (watchlistRepository.existsByUserAndSymbol(user, cleanSymbol)) {
            throw new WatchlistException(
                    cleanSymbol + " is already in your watchlist.",
                    HttpStatus.CONFLICT
            );
        }

        try {
            watchlistRepository.save(new WatchlistItem(cleanSymbol, user));
        } catch (RuntimeException exception) {
            throw new WatchlistException(
                    "Could not save " + cleanSymbol + " to the watchlist.",
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }

        return new WatchlistResponse(
                getSortedSymbols(user),
                cleanSymbol,
                cleanSymbol + " added to your watchlist."
        );
    }

    @Transactional
    public WatchlistResponse removeSymbol(String symbol) {
        AppUser user = currentUserService.getCurrentUser();
        String cleanSymbol = validateSymbol(symbol);
        WatchlistItem item = watchlistRepository.findByUserAndSymbol(user, cleanSymbol)
                .orElseThrow(() -> new WatchlistException(
                        cleanSymbol + " was not found in your watchlist.",
                        HttpStatus.NOT_FOUND
                ));

        try {
            watchlistRepository.delete(item);
        } catch (RuntimeException exception) {
            throw new WatchlistException(
                    "Could not remove " + cleanSymbol + " from the watchlist.",
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }

        return new WatchlistResponse(
                getSortedSymbols(user),
                cleanSymbol,
                cleanSymbol + " removed from your watchlist."
        );
    }

    private String validateSymbol(String symbol) {
        if (symbol == null || symbol.trim().isEmpty()) {
            throw new WatchlistException("Stock symbol is required.", HttpStatus.BAD_REQUEST);
        }

        String cleanSymbol = symbol.trim().toUpperCase();
        if (!cleanSymbol.matches("^[A-Z0-9.\\-]{1,15}$")) {
            throw new WatchlistException(
                    "Invalid stock symbol. Use letters, numbers, dots, or hyphens only.",
                    HttpStatus.BAD_REQUEST
            );
        }

        return cleanSymbol;
    }

    private List<String> getSortedSymbols(AppUser user) {
        try {
            return watchlistRepository.findByUserOrderBySymbolAsc(user)
                    .stream()
                    .map(WatchlistItem::getSymbol)
                    .toList();
        } catch (RuntimeException exception) {
            throw new WatchlistException(
                    "Could not load your watchlist from the database.",
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }
    }
}
