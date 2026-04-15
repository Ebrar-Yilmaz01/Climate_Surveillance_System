package at.qe.skeleton.services;

import at.qe.skeleton.model.Userx;
import at.qe.skeleton.repositories.UserxRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Loads application users from the database for Spring Security authentication.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

	private final UserxRepository userxRepository;

	/**
	 * Creates the service with repository access to persisted users.
	 *
	 * @param userxRepository user repository.
	 */
	public CustomUserDetailsService(UserxRepository userxRepository) {
		this.userxRepository = userxRepository;
	}

	/**
	 * Loads a user by username.
	 *
	 * @param username unique username.
	 * @return user details instance backed by {@link Userx}.
	 * @throws UsernameNotFoundException if no user exists with the supplied username.
	 */
	@Override
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
		return userxRepository.findFirstByUsername(username)
			.orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
	}
}

