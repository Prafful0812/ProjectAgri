package FinalProject.Project.repository;

import FinalProject.Project.model.TransactionRecord;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TransactionRepository extends MongoRepository<TransactionRecord, String> {

}
