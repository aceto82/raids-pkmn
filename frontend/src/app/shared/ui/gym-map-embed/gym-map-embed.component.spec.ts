import { TestBed } from '@angular/core/testing';

import { GymMapEmbedComponent } from './gym-map-embed.component';

/**
 * Tests del mapa embebido de OpenStreetMap extraído del modal de raids
 * (change add-public-raid-share-view, task 3.4).
 */
describe('GymMapEmbedComponent', () => {
  function create(height = 320, title = 'Mapa del gimnasio') {
    TestBed.configureTestingModule({ imports: [GymMapEmbedComponent] });
    const fixture = TestBed.createComponent(GymMapEmbedComponent);
    fixture.componentRef.setInput('coordinates', { latitude: 7.06, longitude: -73.85 });
    fixture.componentRef.setInput('height', height);
    fixture.componentRef.setInput('title', title);
    fixture.detectChanges();
    return fixture;
  }

  it('incrusta el mapa centrado en las coordenadas con marcador del punto', () => {
    const fixture = create();
    const iframe = fixture.nativeElement.querySelector('iframe') as HTMLIFrameElement;

    expect(iframe.src).toContain('openstreetmap.org/export/embed.html');
    expect(iframe.src).toContain('marker=7.06,-73.85');
    expect(iframe.getAttribute('loading')).toBe('lazy');
  });

  it('expone el alto y el título accesible del iframe', () => {
    const fixture = create(360, 'Mapa del gimnasio Norte');
    const iframe = fixture.nativeElement.querySelector('iframe') as HTMLIFrameElement;

    expect(iframe.getAttribute('height')).toBe('360');
    expect(iframe.title).toBe('Mapa del gimnasio Norte');
  });
});
