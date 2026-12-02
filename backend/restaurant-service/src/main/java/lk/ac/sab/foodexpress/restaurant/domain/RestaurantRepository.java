package lk.ac.sab.foodexpress.restaurant.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {

    List<Restaurant> findByOwnerId(Long ownerId);

    @Query("select distinct r.cuisine from Restaurant r order by r.cuisine")
    List<String> findDistinctCuisines();

    /**
     * Search used by the customer landing page. Every filter is optional: a null
     * parameter disables that part of the condition, so one query serves them all.
     */
    @Query("""
           select r from Restaurant r
           where (:city is null or lower(r.city) = lower(:city))
             and (:cuisine is null or lower(r.cuisine) = lower(:cuisine))
             and (:search is null or lower(r.name) like lower(concat('%', :search, '%'))
                                  or lower(r.description) like lower(concat('%', :search, '%')))
             and (:openOnly = false or r.open = true)
           order by r.ratingAverage desc, r.name asc
           """)
    List<Restaurant> search(@Param("city") String city,
                            @Param("cuisine") String cuisine,
                            @Param("search") String search,
                            @Param("openOnly") boolean openOnly);
}
