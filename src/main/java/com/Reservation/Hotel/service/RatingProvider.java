package com.Reservation.Hotel.service;

import com.Reservation.Hotel.repository.ReviewRepository;
import org.springframework.stereotype.Service;

/** Average guest rating per hotel (visible reviews only), used by search sorting and hotel cards. */
@Service
public class RatingProvider {

    private final ReviewRepository reviewRepository;

    public RatingProvider(ReviewRepository reviewRepository) {
        this.reviewRepository = reviewRepository;
    }

    public double averageRating(Long hotelId) {
        Double avg = reviewRepository.averageForHotel(hotelId);
        return avg == null ? 0.0 : avg;
    }

    public long reviewCount(Long hotelId) {
        return reviewRepository.countByHotelIdAndHiddenFalse(hotelId);
    }
}
