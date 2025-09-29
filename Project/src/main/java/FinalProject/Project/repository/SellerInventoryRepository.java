package FinalProject.Project.repository;

import FinalProject.Project.model.SellerInventory;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SellerInventoryRepository extends MongoRepository<SellerInventory, String> {

    Optional<SellerInventory> findBySellerNameAndItemDescriptionAndBatch(
            String sellerName,
            String itemDescription,
            String batch
    );
}