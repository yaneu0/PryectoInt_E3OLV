  PROYECTO INTEGRADOR 
--------------------------
Aplicación para crear una agenda a base de localizaciones. Creado como algo personal para visualizar de manera más fácil
los eventos pendientes, poniéndolos visualmente en un mapa.  El mismo usuario pone las horas, lugar y fecha.
Algunas funcionalidades basadas en LocReminder (de código libre en Github)

------------------------------
REQUERIMIENTOS
-------------------------------
La aplicación solo requiere acceso a la localización al igual que una conexión para conectar al API de OpenStreetMap, el servicio de mapa que utiliza.
Uitliza el mapa al igual que los servicios de ruta. No utiliza una llave de API.

Para utilizarlo solamente se necesita crear el apk y listo. No hay otros requerimientos.

------------------------------
FUNCIONES
------------------------------
- Agregar eventos
- Agregar eventos a localizaciones o viceversa.
    - El usuario puede configurar dirección, hora, si se repite, categorizar.
    - Definir por tipo: "Evento, Trabajo, Escuela, Otro".
- Revisión de historial.
-Utilizar el mapa para rutas de manera normal, de Pin A a Pin B. 

  Todo es guardado de manera local.

------------------------------
LIMITACIONES Y PROBLEMAS
------------------------------
El principal problema conocido es ruta errónea al intentar poner una ruta hacia un lugar el cuál un evento es próximo en la agenda.
La causa de esto es desconocida y ocurre consistentemente. 

