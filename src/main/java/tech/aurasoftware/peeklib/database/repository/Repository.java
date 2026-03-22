package tech.aurasoftware.peeklib.database.repository;

import tech.aurasoftware.peeklib.database.query.Criteria;
import tech.aurasoftware.peeklib.database.query.SortOrder;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface Repository<T> {

    CompletableFuture<T> findById(Object id);

    CompletableFuture<List<T>> findAll();

    CompletableFuture<List<T>> find(Criteria criteria);

    CompletableFuture<List<T>> find(Criteria criteria, SortOrder sortOrder);

    CompletableFuture<List<T>> find(Criteria criteria, SortOrder sortOrder, int limit);

    CompletableFuture<T> findOne(Criteria criteria);

    CompletableFuture<T> save(T entity);

    CompletableFuture<Void> delete(T entity);

    CompletableFuture<Void> deleteById(Object id);

    CompletableFuture<Long> count();

    CompletableFuture<Long> count(Criteria criteria);
}
