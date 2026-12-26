package com.tiendaana.application.port.in;

import com.tiendaana.domain.model.Category;
import java.util.List;

public interface ListCategoriesUseCase {

    List<Category> list();
}
