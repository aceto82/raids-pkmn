import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';
import { Pokemon, PokemonPageResponse } from '../models/pokemon';

/**
 * Servicio HTTP para la API de Pokémon del backend.
 */
@Injectable({ providedIn: 'root' })
export class PokemonsService {

  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.backendUrl;

  /**
   * Busca Pokémon paginados por nombre (sin distinguir mayúsculas).
   */
  searchPokemons(search: string, page = 0, size = 20): Observable<PokemonPageResponse> {
    return this.http.get<PokemonPageResponse>(`${this.baseUrl}/api/v1/pokemons`, {
      params: { search, page, size },
    });
  }

  /**
   * Detalle de un Pokémon por su ID (incluye sprites normal y shiny).
   */
  getPokemon(id: number): Observable<Pokemon> {
    return this.http.get<Pokemon>(`${this.baseUrl}/api/v1/pokemons/${id}`);
  }
}
