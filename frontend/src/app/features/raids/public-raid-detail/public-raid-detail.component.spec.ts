import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute } from '@angular/router';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { PublicRaidDetailComponent } from './public-raid-detail.component';
import { environment } from '@env/environment';
import { buildRaid } from '@app/testing/factories';

/**
 * Tests de la vista pública de una raid (change add-public-raid-share-view,
 * tasks 3.1, 3.2 y 3.4): carga por id, card en modo público con el mapa debajo
 * y estado de no encontrada ante el 404 del endpoint público.
 */
describe('PublicRaidDetailComponent', () => {
  const raid = buildRaid({ id: 'raid-1' });

  /** Petición al detalle público del último `create()`, para asertar la URL. */
  let detailRequest: ReturnType<HttpTestingController['expectOne']>;

  /**
   * Monta el componente con el id de ruta dado y resuelve la petición del
   * detalle con `body`/`status` (por defecto, la raid de prueba con 200).
   */
  async function create(
    raidId = 'raid-1',
    response: { body: object; status: number } = { body: raid, status: 200 },
  ): Promise<ComponentFixture<PublicRaidDetailComponent>> {
    TestBed.configureTestingModule({
      imports: [PublicRaidDetailComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideNoopAnimations(),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: { get: () => raidId } } },
        },
      ],
    });
    const fixture = TestBed.createComponent(PublicRaidDetailComponent);
    fixture.detectChanges();

    detailRequest = TestBed.inject(HttpTestingController).expectOne(
      `${environment.backendUrl}/api/v1/raids/${raidId}`,
    );
    detailRequest.flush(response.body, { status: response.status, statusText: 'OK' });
    // El recurso entrega la respuesta de forma asíncrona: se drenan las
    // microtasks y se refresca el ciclo de cambios antes de asertar.
    await Promise.resolve();
    fixture.detectChanges();
    return fixture;
  }

  afterEach(() => {
    TestBed.inject(HttpTestingController).verify({ ignoreCancelled: true });
  });

  it('consulta el detalle público por el id de la ruta', async () => {
    await create('raid-9');

    expect(detailRequest.request.method).toBe('GET');
    expect(detailRequest.request.url).toBe(`${environment.backendUrl}/api/v1/raids/raid-9`);
  });

  it('muestra la card y el mapa del gimnasio debajo', async () => {
    const fixture = await create();

    expect(fixture.componentInstance.raid()?.id).toBe('raid-1');
    const card = fixture.nativeElement.querySelector('app-raid-card') as HTMLElement;
    expect(card).not.toBeNull();
    expect(card.textContent).toContain('Mewtwo');

    const iframe = fixture.nativeElement.querySelector(
      'app-gym-map-embed iframe',
    ) as HTMLIFrameElement;
    expect(iframe).not.toBeNull();
    expect(iframe.src).toContain('openstreetmap.org/export/embed.html');
    expect(iframe.src).toContain('marker=7.06,-73.85');
  });

  it('no ofrece confirmar ni eliminar en modo público', async () => {
    const fixture = await create();

    expect(fixture.nativeElement.querySelector('.confirm-button')).toBeNull();
    expect(fixture.nativeElement.querySelector('.delete-button')).toBeNull();
    expect(fixture.nativeElement.querySelector('.share-button')).not.toBeNull();
  });

  it('un 404 muestra el estado de raid no disponible', async () => {
    const fixture = await create('raid-404', { body: {}, status: 404 });

    expect(fixture.componentInstance.notFound()).toBeTruthy();
    expect(fixture.componentInstance.raid()).toBeUndefined();
    expect(fixture.nativeElement.textContent).toContain('Esta raid ya no está disponible.');
    expect(fixture.nativeElement.querySelector('app-raid-card')).toBeNull();
  });

  it('otro fallo de red muestra el estado de error', async () => {
    const fixture = await create('raid-500', { body: {}, status: 500 });

    expect(fixture.componentInstance.error()).toBeTruthy();
    expect(fixture.componentInstance.notFound()).toBeFalsy();
    expect(fixture.nativeElement.textContent).toContain('No se pudo cargar la raid.');
  });
});
