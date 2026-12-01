package com.rbdip.bookstore.review;

import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Намеренная архитектурная связанность: чтобы проверить, что автор отзыва
 * действительно покупал товар, сервис напрямую лезет во внутренние
 * репозитории пакета order, вместо обращения через выделенный контракт
 * (интерфейс/событие). Это цель для выделения модуля review по Strangler
 * Fig в ЛР4 - после рефакторинга ArchitectureRulesTest (пакет reference)
 * должен зафиксировать отсутствие такой зависимости.
 */
@Service
public class ReviewService {

    private static final String ANONYMOUS_AUTHOR = "anonymous";

    private final ReviewRepository reviewRepository;
    private final PurchaseLookup purchaseLookup;

    public ReviewService(
            ReviewRepository reviewRepository,
            PurchaseLookup purchaseLookup) {
        this.reviewRepository = reviewRepository;
        this.purchaseLookup = purchaseLookup;
    }

    public Review addReview(Long productId, String authorName, Integer rating, String comment) {
        // NB: в текущей "грязной" версии verifiedPurchase не используется дальше,
        // но сам факт прямого обращения к order-репозиториям отсюда - и есть
        // намеренная связанность, которую нужно устранить.

        purchaseLookup.hasPurchaseData();

        Review review = new Review(
                productId,
                authorName == null ? ANONYMOUS_AUTHOR : authorName,
                rating,
                comment);

        return reviewRepository.save(review);
    }

    public List<Review> listReviews(Long productId) {
        return reviewRepository.findByProductId(productId);
    }
}
