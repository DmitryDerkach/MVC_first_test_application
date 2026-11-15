package dao;

import java.util.List;
import java.util.Optional;

/* Описание (2026): общий контракт DAO: K - тип id, T - сущность. Пять операций CRUD (найти все, найти по id, удалить,
 * обновить, сохранить) - тот же набор, что в Spring Data даёт интерфейс CrudRepository. */
public interface Dao <K,T> {
	List<T> findAll();
	
	Optional<T> findById(K id);
	
	boolean delete(K id);
	
	void update (T entity);
	
	T save(T entity);
}
