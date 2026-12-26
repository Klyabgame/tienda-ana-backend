package com.tiendaana.application.port.out;

import com.tiendaana.domain.model.Category;
import java.util.List;

public interface CategoryRepositoryPort {

    List<Category> findAll();
}
