export interface PokemonSprites {
  front_default: string;
  front_shiny: string;
}

export interface Pokemon {
  id: number;
  name: string;
  types: string[];
  spriteUrl: string;
  sprites: PokemonSprites;
}

export interface PokemonSummary {
  id: number;
  name: string;
  types: string[];
  spriteUrl: string;
}

export interface PokemonPageResponse {
  content: PokemonSummary[];
  totalPages: number;
  totalElements: number;
  pageNumber: number;
  pageSize: number;
}
