# Zona 6 Auto

App de Android Auto para ver en la pantalla del coche los centros de Zona 6 con su semáforo, una nota corta, y botones para navegar hasta el centro o llamar al responsable.

## Descargar

Cada cambio en el código compila la app automáticamente. El instalable está siempre en:

**Releases → "Zona 6 Auto - última versión" → `Zona6Auto.apk`**

## Instalar en el móvil

1. Descarga `Zona6Auto.apk` y ábrelo. Si el móvil lo pide, permite instalar apps de este origen.
2. Abre la app y rellena los centros (dirección, responsable, teléfono, semáforo y nota), o importa un CSV.

## Activarla en Android Auto (solo la primera vez)

1. Ajustes del móvil → Android Auto.
2. Toca 10 veces seguidas en "Versión" y acepta el aviso.
3. Menú ⋮ → Ajustes para desarrolladores → activa **Fuentes desconocidas**.
4. Conecta el USB al coche: aparece el icono "Zona 6 Auto".

## Formato del CSV

```
nombre;direccion;responsable;telefono;estado;nota
Málaga;Calle Ejemplo 1, Málaga;Nombre;600000000;rojo;Saturación 92%
```

`estado`: verde, ambar o rojo.

## Marcador Retro

`MarcadorRetro.apk` muestra un cuadro de relojes ochentero en la pantalla del coche. La velocidad sale del coche si la comparte con Android Auto y, si no, del GPS del móvil. La gasolina y la batería híbrida solo aparecen si el coche las comparte.

1. Instala el APK, ábrelo una vez en el móvil y acepta los permisos.
2. Conecta el móvil al coche y abre "Marcador Retro" en la lista de apps.

El diseño está en `marcador/src/main/assets/marcador.html`. Es una app de uso propio: usa la categoría de navegación de Android Auto para poder dibujar en la pantalla y no está pensada para Google Play.
