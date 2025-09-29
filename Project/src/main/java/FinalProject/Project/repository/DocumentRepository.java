package FinalProject.Project.repository;

import FinalProject.Project.model.DocumentRecord;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DocumentRepository extends MongoRepository<DocumentRecord, String> {

}
