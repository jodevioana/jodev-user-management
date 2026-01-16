package com.jodev.userservice.model.persistence;

import com.jodev.userservice.exception.UnknownFilterException;
import com.jodev.userservice.persistence.UserDao;
import java.util.Arrays;
import java.util.function.Function;
import lombok.AllArgsConstructor;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Enum representing the available filters that can be used for searching user data.
 * Each filter corresponds to a specific field in the user entity and defines
 * which search query to use from the DAO based on the provided filtering value and pagination information.
 */
@AllArgsConstructor
public enum Filter {
  FIRST_NAME("firstName") {
    @Override
    public Function<UserDao, Page<UserEntity>> getSearchConsumer(String value, Pageable pageable) {
      return userDao -> userDao.findByFirstNameEquals(value, pageable);
    }
  },
  LAST_NAME("lastName") {
    @Override
    public Function<UserDao, Page<UserEntity>> getSearchConsumer(String value, Pageable pageable) {
      return userDao -> userDao.findByLastNameEquals(value, pageable);
    }
  },
  NICKNAME("nickname") {
    @Override
    public Function<UserDao, Page<UserEntity>> getSearchConsumer(String value, Pageable pageable) {
      return userDao -> userDao.findByNicknameEquals(value, pageable);
    }
  },
  EMAIL("email") {
    @Override
    public Function<UserDao, Page<UserEntity>> getSearchConsumer(String value, Pageable pageable) {
      return userDao -> userDao.findByEmailEquals(value, pageable);
    }
  },
  COUNTRY("country") {
    @Override
    public Function<UserDao, Page<UserEntity>> getSearchConsumer(String value, Pageable pageable) {
      return userDao -> userDao.findByCountryEquals(value, pageable);
    }
  },
  UNKNOWN("unknown") {
    @Override
    public Function<UserDao, Page<UserEntity>> getSearchConsumer(String value, Pageable pageable) {
      return userDao -> {
        throw new UnknownFilterException("The provided filter in the request is unknown.");
      };
    }
  };

  private final String name;

  public abstract Function<UserDao, Page<UserEntity>> getSearchConsumer(String value, Pageable pageable);

  /**
   * Returns a filter pair composed of the key and value to search for.
   * Accepts only one filter.
   * If no filter name is found, UNKNOWN will be returned.
   *
   * @param query the query to build the filter pair from. Ex: firstName:Ioana, country:RO
   */
  public static Pair<Filter, String> fromQuery(String query) {
    var values = query.split(":");

    if (values.length != 2) {
      return Pair.of(UNKNOWN, query);
    }

    var filterName = Arrays.stream(Filter.values())
        .filter(entry -> entry.name.equalsIgnoreCase(values[0]))
        .findFirst()
        .orElse(UNKNOWN);
    return Pair.of(filterName, values[1]);
  }
}
