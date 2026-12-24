package me.whereareiam.yui.identica.repository;

import me.whereareiam.yui.identica.entity.NetworkNameEntity;
import org.springframework.data.repository.Repository;

import java.util.Optional;

/**
 * The rows of {@code identica_networks}, what each network calls itself.
 */
public interface NetworkNameRepository extends Repository<NetworkNameEntity, String> {
	Optional<NetworkNameEntity> findById(String network);

	NetworkNameEntity save(NetworkNameEntity name);
}
