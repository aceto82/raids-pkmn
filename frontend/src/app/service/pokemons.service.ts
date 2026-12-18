import { Injectable } from '@angular/core';
import { HttpResourceRequest } from '@angular/common/http';

import { environment } from '../../environments/environment';

/**
 * Servicio HTTP para la API de Pokémon del backend.
 *
 * Expone descriptores de petición (`HttpResourceRequest`) en lugar de `Observable`:
 * los componentes leen el catálogo con `httpResource()`, que se encarga de la
 * cancelación y la limpieza al destruir (change migrate-async-state-to-resource).
 */
@Injectable({ providedIn: 'root' })
export class PokemonsService {
  private readonly baseUrl = environment.backendUrl;

  /**
   * Busca Pokémon paginados por nombre (sin distinguir mayúsculas).
   */
  searchPokemonsRequest(search: string, page = 0, size = 20): HttpResourceRequest {
    return { url: `${this.baseUrl}/api/v1/pokemons`, params: { search, page, size } };
  }

  /**
   * Detalle de un Pokémon por su ID (incluye sprites normal y shiny).
   */
  getPokemonRequest(id: number): HttpResourceRequest {
    return { url: `${this.baseUrl}/api/v1/pokemons/${id}` };
  }
}
