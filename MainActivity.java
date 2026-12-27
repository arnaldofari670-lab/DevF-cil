package com.devfacil;

import android.app.*;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
import java.util.regex.*;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
  private LinearLayout list;
  private final ExecutorService bg = Executors.newSingleThreadExecutor();
  private final Handler ui = new Handler(Looper.getMainLooper());
  private final Shizuku.OnBinderReceivedListener ready = this::draw;
  private final Shizuku.OnRequestPermissionResultListener perm = (c, r) -> draw();

  // # = sección. S|nombre|descripción|clave|encendido|apagado|predeterminado
  // L|nombre|descripción|texto=comando;...   I|nombre|descripción
  private static final String[] ITEMS = {
    "#General",
    "I|Memoria|Muestra cuánta memoria usan las apps.",
    "I|Crear reporte de errores|Junta datos del teléfono. Puede incluir información privada.",
    "I|Bloqueo de pantalla|Pide desbloquear el teléfono para usarlo.",
    "I|Contraseña de respaldo de escritorio|Protege las copias hechas desde una computadora.",
    "S|Pantalla activa|No apaga la pantalla mientras carga.|global/stay_on_while_plugged_in|7|0|0",
    "I|Límite de temperatura de carga|Controla la carga cuando hay calor. Mejor dejarlo activado.",
    "I|Modo de ahorro de energía|Reduce el gasto de batería.",
    "I|Habilitar log de captura e inspección de HCI vía Bluetooth|Registra los datos Bluetooth.",
    "I|Habilitar desbloqueo OEM|Permite desbloquear el arranque. No lo toques si no sabes para qué.",
    "I|Servicios en ejecución|Muestra lo que está funcionando ahora.",
    "I|Implementación de WebView|El motor que muestra páginas web dentro de las apps.",
    "I|Habilitar multiproceso WebView|Separa las páginas web para que fallen menos.",
    "S|Actualizaciones automáticas del sistema|Instala actualizaciones al reiniciar.|global/ota_disable_automatic_update|0|1|0",
    "I|Modo demostración|Muestra una barra de estado limpia para capturas.",
    "#Depuración",
    "S|Depuración USB|Deja que una computadora controle el teléfono. Cambiarla puede detener Shizuku.|global/adb_enabled|1|0|0",
    "I|Revocar permisos de depuración USB|Olvida las computadoras autorizadas.",
    "S|Depuración inalámbrica|Depuración por Wi-Fi. Cambiarla puede afectar a Shizuku.|global/adb_wifi_enabled|1|0|0",
    "I|Preguntar siempre al conectarse a USB|Pregunta qué hacer al conectar el cable.",
    "I|Permitir depuración ADB solo en modo carga|Permite depurar con el USB en solo carga.",
    "I|Seleccionar aplicación de ubicación de prueba|Deja que una app simule tu ubicación.",
    "I|Habilitar inspección de atributos de vista|Para programadores: revisa las pantallas.",
    "I|Seleccionar la aplicación de depuración|Elige la app que se va a analizar.",
    "I|Esperar al depurador|La app elegida espera antes de abrirse.",
    "S|Verificar aplicaciones vía USB|Revisa apps instaladas desde la computadora.|global/verifier_verify_adb_installs|1|0|1",
    "I|Tamaño de memoria intermedia de registrador|Espacio para guardar registros.",
    "I|Aumentar legibilidad bajo luz solar|Mejora la visibilidad al sol.",
    "I|Cambios de compatibilidad con aplicaciones|Para probar apps. Mejor no tocar.",
    "I|Mostrar frecuencia de actualización de pantalla|Muestra los Hz en pantalla.",
    "I|Permitir módem simulado|Solo para pruebas. Puede dejarte sin señal.",
    "#Redes y Bluetooth",
    "I|Certificado de pantalla inalámbrica|Muestra opciones para proyectar la pantalla.",
    "I|Habilitar registros detallados de Wi-Fi|Guarda más datos del Wi-Fi.",
    "S|Datos móviles siempre activos|Cambia de red más rápido, pero gasta batería.|global/mobile_data_always_on|1|0|0",
    "S|Acceso compartido a Internet acelerado por hardware|Ayuda al compartir internet.|global/tether_offload_disabled|0|1|0",
    "I|Seleccionar configuración de USB|Carga, archivos, fotos, etc.",
    "I|Mostrar dispositivos Bluetooth de baja energía sin nombre|Muestra sus direcciones.",
    "I|Códec de audio Bluetooth|Formato del sonido inalámbrico.",
    "I|Velocidad de muestra de audio Bluetooth|Detalle del sonido.",
    "I|Bits de audio Bluetooth por muestra|Calidad de cada muestra.",
    "I|Modo de canal de audio Bluetooth|Sonido mono o estéreo.",
    "I|Máximo de dispositivos Bluetooth de audio conectados|Cuántos a la vez.",
    "I|Interceptar los comandos de reproducción automática de periféricos Bluetooth|Evita que la música arranque sola.",
    "I|Deshabilitar LE audio de Bluetooth|Apaga el audio de bajo consumo.",
    "I|Versión de AVRCP del Bluetooth|Controles de música.",
    "I|Versión de MAP de Bluetooth|Acceso a mensajes desde el auto.",
    "#Ingreso y dibujo",
    "S|Mostrar punteos|Dibuja un punto donde tocas.|system/show_touches|1|0|0",
    "S|Ubicación del puntero|Muestra líneas y coordenadas.|system/pointer_location|1|0|0",
    "I|Ver actualizaciones de superficies|La pantalla parpadea al cambiar.",
    "S|Mostrar límites de diseño|Dibuja bordes de botones y textos.|prop/debug.layout|true|false|false",
    "L|Escala de animación de ventana|Velocidad de ventanas.|W",
    "L|Escala de animación de transición|Velocidad al cambiar de pantalla.|T",
    "L|Escala de duración de la animación|Velocidad de animaciones.|A",
    "L|Simular pantallas secundarias|Crea una pantalla falsa encima.|No=settings delete global overlay_display_devices;720p=settings put global overlay_display_devices 1280x720/213",
    "L|Ancho más pequeño|Tamaño de todo en pantalla. Se deshace solo si no confirmas.|D",
    "#Renderización y multimedia",
    "I|Forzar renderización de GPU|Usa el chip gráfico para dibujar.",
    "S|Ver vistas actualizadas de GPU|Marca lo que se redibuja. Parpadea.|prop/debug.hwui.show_dirty_regions|true|false|false",
    "S|Mostrar actualizaciones de la capa de hardware|Ilumina capas en verde.|prop/debug.hwui.show_layers_updates|true|false|false",
    "S|Depurar exceso de GPU|Colorea lo que se dibuja de más.|prop/debug.hwui.overdraw|show|false|false",
    "S|Depurar operaciones de recorte no rectangular|Resalta recortes curvos.|prop/debug.hwui.show_non_rect_clip|highlight|hide|hide",
    "S|Forzar MSAA 4x|Suaviza bordes en algunos juegos. Gasta más.|prop/debug.egl.force_msaa|true|false|false",
    "I|Desactivar superposiciones HW|Combina la pantalla solo con la GPU.",
    "L|Simular espacio de color|Simula daltonismo.|No=settings put secure accessibility_display_daltonizer_enabled 0;Gris=C 0;Deuteranomalía=C 12;Protanomalía=C 11;Tritanomalía=C 13",
    "I|Configurar procesador de GPU|Elige cómo se dibuja.",
    "S|Deshabilitar enrutamiento de audio USB|No manda el sonido solo al USB.|secure/usb_audio_automatic_routing_disabled|1|0|0",
    "#Monitoreo y aplicaciones",
    "I|Modo estricto|Parpadea si una app se traba.",
    "S|Perfil de procesamiento GPU|Barras que miden fluidez.|prop/debug.hwui.profile|visual_bars|false|false",
    "I|Eliminar actividades|Cierra pantallas al salir. Puede molestar.",
    "I|Lím de proc en segundo plano|Cuántas apps quedan abiertas.",
    "S|Errores sin respuesta|Avisa si una app de fondo no responde.|secure/anr_show_background|1|0|0",
    "I|Aplicaciones inactivas|Muestra apps en reposo.",
    "S|Descarga forzosa de aplicaciones en almacenamiento externo|Permite instalar en la tarjeta SD.|global/force_allow_on_external|1|0|0",
    "S|Forzar actividades para que se pueda ajustar su tamaño|Pantalla dividida en más apps.|global/force_resizable_activities|1|0|0",
    "L|Restablecer los contadores del límite de velocidad del gestor de accesos directos|Reinicia un límite interno.|Restablecer=cmd shortcut reset-throttling",
    "S|Burbujas|Notificaciones flotantes.|secure/notification_bubbles|1|0|1"
  };

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    list = new LinearLayout(this);
    list.setOrientation(LinearLayout.VERTICAL);
    list.setPadding(40, 40, 40, 80);
    ScrollView s = new ScrollView(this);
    s.addView(list);
    setContentView(s);
    Shizuku.addBinderReceivedListenerSticky(ready);
    Shizuku.addRequestPermissionResultListener(perm);
    draw();
  }

  @Override protected void onDestroy() {
    Shizuku.removeBinderReceivedListener(ready);
    Shizuku.removeRequestPermissionResultListener(perm);
    super.onDestroy();
  }

  private TextView text(String t, int size) {
    TextView v = new TextView(this);
    v.setText(t); v.setTextSize(size); v.setPadding(0, 8, 0, 8);
    list.addView(v);
    return v;
  }

  private void button(String t, Runnable r) {
    Button v = new Button(this);
    v.setText(t); v.setAllCaps(false); v.setOnClickListener(x -> r.run());
    list.addView(v);
  }

  private void openDev() {
    try { startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)); }
    catch (Exception e) { toast("No se pudo abrir"); }
  }

  private void draw() {
    list.removeAllViews();
    text("DevFácil", 28);
    button("Abrir Opciones de desarrollador", this::openDev);
    if (!Shizuku.pingBinder()) {
      text("Inicia Shizuku Next y vuelve aquí.", 16);
      button("Reintentar", this::draw);
      return;
    }
    if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
      button("Dar permiso", () -> Shizuku.requestPermission(1));
      return;
    }
    for (String row : ITEMS) item(row);
  }

  private void item(String row) {
    if (row.startsWith("#")) { text("\n" + row.substring(1).toUpperCase(), 14); return; }
    String[] o = row.split("\\|");
    if (o[0].equals("S")) toggle(o);
    else {
      TextView t = text(o[1], 18);
      if (o[0].equals("I")) t.setOnClickListener(v -> openDev());
      else button("Elegir", () -> choose(o[1], o[3]));
    }
    text(o[0].equals("I") ? o[2] + " (toca el nombre)" : o[2], 13);
  }

  private void toggle(String[] o) {
    String[] k = o[3].split("/");
    boolean prop = k[0].equals("prop");
    Switch w = new Switch(this);
    w.setText(o[1]); w.setTextSize(18); w.setEnabled(false);
    list.addView(w);
    run(prop ? "getprop " + k[1] : "settings get " + k[0] + " " + k[1], out -> {
      String now = out.isEmpty() || out.equals("null") ? o[6] : out;
      w.setChecked(!now.equals(o[5]) && !now.equals("0") && !now.equals("false"));
      if (o[5].equals("1")) w.setChecked(now.equals(o[4]));
      w.setEnabled(true);
      w.setOnClickListener(v -> {
        String val = w.isChecked() ? o[4] : o[5];
        String cmd = prop ? "setprop " + k[1] + " " + val + "; service call activity 1599295570 >/dev/null"
                          : "settings put " + k[0] + " " + k[1] + " " + val;
        if (k[1].startsWith("adb")) new AlertDialog.Builder(this).setMessage(o[2])
            .setPositiveButton("Cambiar", (d, i) -> run(cmd, x -> {}))
            .setNegativeButton("Cancelar", (d, i) -> w.toggle())
            .setOnCancelListener(d -> w.toggle()).show();
        else run(cmd, x -> {});
      });
    });
  }

  private void choose(String title, String spec) {
    if (spec.equals("D")) { width(); return; }
    String key = spec.equals("W") ? "window_animation_scale" : spec.equals("T") ? "transition_animation_scale"
        : spec.equals("A") ? "animator_duration_scale" : null;
    String[] parts = key != null ? new String[]{"0", "0.5", "1.0", "1.5", "2.0"} : spec.split(";");
    String[] names = new String[parts.length];
    String[] cmds = new String[parts.length];
    for (int i = 0; i < parts.length; i++) {
      if (key != null) { names[i] = parts[i]; cmds[i] = "settings put global " + key + " " + parts[i]; continue; }
      String[] p = parts[i].split("=", 2);
      names[i] = p[0];
      cmds[i] = p[1].startsWith("C ") ? "settings put secure accessibility_display_daltonizer " + p[1].substring(2)
          + "; settings put secure accessibility_display_daltonizer_enabled 1" : p[1];
    }
    new AlertDialog.Builder(this).setTitle(title)
        .setItems(names, (d, i) -> run(cmds[i], x -> toast("Listo: " + names[i]))).show();
  }

  private void width() {
    String[] v = {"360", "392", "423", "450"};
    new AlertDialog.Builder(this).setTitle("Ancho (dp)").setItems(v, (d, i) ->
      run("wm density", old -> {
        Matcher m = Pattern.compile("Override density: (\\d+)").matcher(old);
        String undo = m.find() ? "wm density " + m.group(1) : "wm density reset";
        android.graphics.Rect r = getWindowManager().getMaximumWindowMetrics().getBounds();
        int dpi = Math.min(r.width(), r.height()) * 160 / Integer.parseInt(v[i]);
        run("wm density " + dpi, x -> {
          Runnable back = () -> run(undo, y -> {});
          ui.postDelayed(back, 15000);
          AlertDialog a = new AlertDialog.Builder(this).setMessage("¿Conservar este tamaño?")
            .setPositiveButton("Conservar", (q, j) -> ui.removeCallbacks(back))
            .setNegativeButton("Deshacer", (q, j) -> { ui.removeCallbacks(back); back.run(); })
            .setCancelable(false).show();
          ui.postDelayed(a::dismiss, 15000);
        });
      })).show();
  }

  private void toast(String t) { Toast.makeText(this, t, Toast.LENGTH_SHORT).show(); }

  private void run(String cmd, Consumer<String> done) {
    bg.execute(() -> {
      try {
        java.lang.reflect.Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
        m.setAccessible(true);
        java.lang.Process p = (java.lang.Process) m.invoke(null, new String[]{"sh", "-c", cmd + " 2>&1"}, null, null);
        String out = new String(p.getInputStream().readAllBytes()).trim();
        if (p.waitFor() != 0) throw new Exception(out);
        ui.post(() -> done.accept(out));
      } catch (Exception e) {
        ui.post(() -> toast("Tu teléfono no permitió el cambio"));
      }
    });
  }
}
