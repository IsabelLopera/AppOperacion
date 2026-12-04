package com.example.appoperaciones;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import com.example.appoperaciones.Fragmentos.ActasFragment;
import com.example.appoperaciones.Fragmentos.BloqueoTiendaFragment;
import com.example.appoperaciones.Fragmentos.ConsultaBloqueosFragment;
import com.example.appoperaciones.Fragmentos.EgresosFragment;
import com.example.appoperaciones.Fragmentos.EncuestaTiendaFragment;
import com.example.appoperaciones.Fragmentos.EstadisticaPlatFragment;
import com.example.appoperaciones.Fragmentos.EstadisticaPromFragment;
import com.example.appoperaciones.Fragmentos.EstadoPedidoTFragment;
import com.example.appoperaciones.Fragmentos.EstadoTiendasFragment;
import com.example.appoperaciones.Fragmentos.HorarioAdminFragment;
import com.example.appoperaciones.Fragmentos.InicioFragment;
import com.example.appoperaciones.Fragmentos.MonitoreoFragment;
import com.example.appoperaciones.Fragmentos.OperacionVentasFragment;
import com.example.appoperaciones.Fragmentos.ReporteGeneralFragment;
import com.example.appoperaciones.Fragmentos.ResultEncuestaFragment;
import com.example.appoperaciones.Servicios.ActasApiClient;
import com.example.appoperaciones.Servicios.ApiConfig;
import com.example.appoperaciones.Servicios.GenerarReporteOperacion;
import com.example.appoperaciones.Servicios.GenerarReporteOperacionVenta;
import com.example.appoperaciones.Servicios.ObtenerEncuestaTiendasAPP;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.gson.JsonObject;

import org.checkerframework.checker.units.qual.A;
import org.jetbrains.annotations.NotNull;
import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

public class ReportesOperacionActivity extends AppCompatActivity {
    private ActionBarDrawerToggle drawerToggle;
    private DrawerLayout drawer;
    private FirebaseAuth mAuth;
    private GoogleSignInClient googleSignInClient;
    private  SharedPreferences sharedPref;
    private SharedPreferences.Editor editor;
    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    private Menu menu;
    private Dialog dialog;



    @Override
    public boolean onOptionsItemSelected(@NotNull MenuItem item) {
        if(drawerToggle.onOptionsItemSelected(item)){
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reportes_operacion);
        // drawer es el layout del activity que contiene el Navigation Drawer y los activities con los que está vinculado
        drawer = findViewById(R.id.drawer_layout);

        // navigationView es el menú Navigation Drawer
        NavigationView navigationView = findViewById(R.id.nav_view);
        drawerToggle = new ActionBarDrawerToggle(this, drawer,R.string.open,R.string.close);
        drawer.addDrawerListener(drawerToggle);
        drawerToggle.syncState();
        menu = navigationView.getMenu();

        mAuth = FirebaseAuth.getInstance();
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();

        googleSignInClient = GoogleSignIn.getClient(this, gso);
        if(savedInstanceState == null){
            getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container,new InicioFragment()).commit();
            navigationView.setCheckedItem(R.id.home);
        }

        sharedPref = this.getSharedPreferences("SESIONES", Context.MODE_PRIVATE);
        editor = sharedPref.edit();

        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        if (ApiConfig.IS_LOCAL && getSupportActionBar() != null) {
            getSupportActionBar().setSubtitle("LOCAL: " + ApiConfig.BASE_URL);
        }
        navigationView.setNavigationItemSelectedListener(new NavigationView.OnNavigationItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NotNull MenuItem item) {
                switch (item.getItemId()) {

                    case R.id.home:{
                        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container,new InicioFragment()).commit();
                        break;
                    }
                    case R.id.reporteGeneral:{
                        GenerarReporteGeneral();
                        break;

                    }
                    case R.id.estado_tienda:{
                        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container,new EstadoTiendasFragment()).commit();

                        break;
                    }

                    case R.id.operacion_venta:{
                       GenerarReporteOperacionVenta();

                        break;
                    }

                    case R.id.estado_pedido:{
                        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container,new EstadoPedidoTFragment()).commit();


                        break;
                    }

                    case R.id.horario_admin:{
                       getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container,new HorarioAdminFragment()).commit();
                        break;
                    }

                    case R.id.configurar_tiendas:{
                        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container,new BloqueoTiendaFragment()).commit();

                        break;
                    }

                    case R.id.egresos:{
                        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container,new EgresosFragment()).commit();

                        break;
                    }

                    case R.id.bloqueos:{
                        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container,new ConsultaBloqueosFragment()).commit();
                        break;
                    }

                    case R.id.estadistica_promocion:{
                        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container,new EstadisticaPromFragment()).commit();
                        break;
                    }

                    case R.id.estadistica_plataforma:{
                        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container,new EstadisticaPlatFragment()).commit();
                        break;
                    }

                    case R.id.encuesta_tienda:{
                        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container,new EncuestaTiendaFragment()).commit();

                        break;
                    }
                    case R.id.resultado_encuesta:{
                        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container,new ResultEncuestaFragment()).commit();

                        break;
                    }

                    case R.id.actas_formatos:{
                        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container,new ActasFragment()).commit();
                        break;
                    }

                    case R.id.monitoreo:{
                        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container,new MonitoreoFragment()).commit();

                        break;
                    }


                    case R.id.cerrar_sesion:{
                        logout();
                        break;
                    }


                }
                drawer.closeDrawer(GravityCompat.START);
                return true;
            }
        });

    }

    private void logout() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        GoogleSignInAccount account = GoogleSignIn.getLastSignedInAccount(this);

        if (currentUser != null) {
            mAuth.signOut();
        }
        if(account != null) {
            googleSignInClient.signOut().addOnCompleteListener(new OnCompleteListener<Void>() {
                @Override
                public void onComplete(Task<Void> task) {
                    if(!task.isSuccessful()){
                        Toast.makeText(getApplicationContext(),"No se pudo cerrar la sesion en google" , Toast.LENGTH_LONG).show();
                    }
                }
            });
        }
        editor.putString("rol","");
        editor.putString("permisos","");
        editor.putString("documento","");
        editor.putString("email","");
        editor.putInt("idusuario_web", 0);
        editor.putBoolean("es_admin", false);
        editor.putBoolean("tiene_config_app_mysql", false);
        editor.apply();
        Main();

    }



    private  void  Main(){
        Intent intent = new Intent(ReportesOperacionActivity.this, LoginActivity.class);
        startActivity(intent);
        finish();
    }


    @Override
    public void onBackPressed() {
        if(drawer.isDrawerOpen(GravityCompat.START)){
            drawer.closeDrawer(GravityCompat.START);
        }else {
            super.onBackPressed();
        }

    }


    private static final int[] MENU_PERMISSION_IDS = new int[]{
            R.id.reporteGeneral,
            R.id.estado_tienda,
            R.id.operacion_venta,
            R.id.estado_pedido,
            R.id.configurar_tiendas,
            R.id.egresos,
            R.id.bloqueos,
            R.id.horario_admin,
            R.id.estadistica_promocion,
            R.id.estadistica_plataforma,
            R.id.encuesta_tienda,
            R.id.resultado_encuesta,
            R.id.actas_formatos,
            R.id.monitoreo
    };

    private void aplicarPermisosMenu(Set<String> codigosPermitidos, boolean esAdmin) {
        if (menu == null) return;
        for (int resId : MENU_PERMISSION_IDS) {
            MenuItem mi = menu.findItem(resId);
            if (mi == null) continue;
            if (esAdmin) {
                mi.setVisible(true);
            } else {
                String codeName = getResources().getResourceEntryName(resId);
                mi.setVisible(codigosPermitidos != null && codigosPermitidos.contains(codeName));
            }
        }
    }

    private void verificarPermisos(String permisos) {
        Set<String> codigos = new HashSet<>();
        try {
            JSONArray jsonArray = new JSONArray(permisos);
            for (int i = 0; i < jsonArray.length(); i++) {
                String c = jsonArray.optString(i, "");
                if (!c.isEmpty()) {
                    codigos.add(c);
                }
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        boolean cachedAdmin = sharedPref.getBoolean("es_admin", false);
        aplicarPermisosMenu(codigos, cachedAdmin);
    }


    @Override
    protected void onStart() {
        super.onStart();
        ObtenerRol();


    }

    // Interfaz para manejar los resultados de la verificación de permisos
    interface OnPermisosVerificadosListener {
        void onPermisosVerificados(boolean tienePermisos);
    }


     void ObtenerRol() {
         android.widget.ProgressBar mainPb = findViewById(R.id.progressBar);
         String cachedPerms = sharedPref.getString("permisos", "");
         if (!cachedPerms.isEmpty()) {
             verificarPermisos(cachedPerms);
         } else if (mainPb != null) {
             mainPb.setVisibility(android.view.View.VISIBLE);
         }

         // Fuente principal autoritativa: MySQL permisos (ReportesG) via /ObtenerPermisosAPP
         ActasApiClient.obtenerPermisosApp(new ActasApiClient.ApiCallback<org.json.JSONObject>() {
             @Override
             public void onSuccess(org.json.JSONObject data) {
                 if (isFinishing() || isDestroyed() || menu == null) return;
                 if (mainPb != null) mainPb.setVisibility(android.view.View.GONE);

                 boolean autorizado = data.optBoolean("autorizado", false);
                 if (!autorizado) {
                     Toast.makeText(getApplicationContext(), "Tu usuario fue desactivado o no tiene autorización.", Toast.LENGTH_LONG).show();
                     logout();
                     return;
                 }

                 int idUsuarioWeb = data.optInt("idusuario_web", 0);
                 boolean esAdmin = data.optBoolean("es_admin", false);
                 boolean tieneConfigAppMysql = data.optBoolean("tiene_config_app_mysql", false);
                 String doc = data.optString("documento", "");
                 if (!doc.isEmpty()) {
                     editor.putString("documento", doc);
                 }

                 JSONArray mods = data.optJSONArray("modulos");
                 JSONArray legacy = data.optJSONArray("legacy_permisos");
                 Set<String> modSet = new HashSet<>();
                 if (mods != null) {
                     for (int i = 0; i < mods.length(); i++) {
                         String cod = mods.optString(i, "");
                         if (!cod.isEmpty()) modSet.add(cod);
                     }
                 }

                 Set<String> visibles = new HashSet<>();
                 if (esAdmin) {
                     aplicarPermisosMenu(modSet, true);
                     for (int resId : MENU_PERMISSION_IDS) {
                         visibles.add(getResources().getResourceEntryName(resId));
                     }
                 } else if (tieneConfigAppMysql) {
                     // 100% gobernado por MySQL ReportesG (Firestore Roles ya no aplica)
                     visibles.addAll(modSet);
                     aplicarPermisosMenu(visibles, false);
                 } else {
                     // Puente de transicion mientras se asignan modulos App Operaciones en ReportesG
                     visibles.addAll(modSet);
                     if (legacy != null) {
                         for (int i = 0; i < legacy.length(); i++) {
                             String lp = legacy.optString(i, "");
                             if (!lp.isEmpty()) visibles.add(lp);
                         }
                     }
                     aplicarPermisosMenu(visibles, false);
                     if (idUsuarioWeb > 0) {
                         MenuItem actasItem = menu.findItem(R.id.actas_formatos);
                         if (actasItem != null) {
                             actasItem.setVisible(modSet.contains("actas_formatos"));
                         }
                     }
                 }

                 editor.putInt("idusuario_web", idUsuarioWeb);
                 editor.putBoolean("es_admin", esAdmin);
                 editor.putBoolean("tiene_config_app_mysql", tieneConfigAppMysql);
                 editor.putString("permisos", new JSONArray(visibles).toString());
                 editor.apply();
             }

             @Override
             public void onError(String message) {
                 // Respaldo legacy en Firestore si no hay conectividad con Tomcat
                 cargarRolesLegacyFirestore(mainPb, cachedPerms);
             }
         });
     }

     private void cargarRolesLegacyFirestore(android.widget.ProgressBar mainPb, String cachedPerms) {
         try {
             String rol = sharedPref.getString("rol", "");
             if (rol == null || rol.trim().isEmpty()) {
                 if (mainPb != null) mainPb.setVisibility(android.view.View.GONE);
                 return;
             }
             List<String> pm = new ArrayList<>();
             JSONArray jsonArray = new JSONArray(rol);
             int totalConsultas = jsonArray.length();
             if (totalConsultas == 0) {
                 if (mainPb != null) mainPb.setVisibility(android.view.View.GONE);
                 return;
             }
             AtomicInteger consultasCompletadas = new AtomicInteger(0);
             for (int i = 0; i < totalConsultas; i++) {
                 String rolId = jsonArray.getString(i);
                 db.collection("Roles").document(rolId).get()
                         .addOnCompleteListener(task -> {
                             if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                                 Object pObj = task.getResult().get("permisos");
                                 if (pObj instanceof List) {
                                     pm.addAll((List<String>) pObj);
                                 }
                             }
                             if (consultasCompletadas.incrementAndGet() == totalConsultas) {
                                 if (mainPb != null) mainPb.setVisibility(android.view.View.GONE);
                                 if (!pm.isEmpty()) {
                                     editor.putString("permisos", pm.toString());
                                     editor.apply();
                                     verificarPermisos(pm.toString());
                                 } else if (cachedPerms.isEmpty()) {
                                     Toast.makeText(getApplicationContext(), "No se pudieron cargar los permisos.", Toast.LENGTH_SHORT).show();
                                 }
                             }
                         });
             }
         } catch (JSONException e) {
             if (mainPb != null) mainPb.setVisibility(android.view.View.GONE);
             e.printStackTrace();
         }
     }


   private void  GenerarReporteGeneral(){
       try {
           GenerarReporteOperacion service = new GenerarReporteOperacion(this);
           Dialog dialog = new Dialog(this, R.style.CustomAlertDialog);
           dialog.setContentView(R.layout.custom_dialog);
           dialog.setCancelable(true);
           service.setAsyncTaskListener(new AsyncTaskListener() {
                   @Override
                   public void showProgressBar() {
                       if(!isFinishing() && !isDestroyed() && !dialog.isShowing()){
                           dialog.show();
                       }
                   }

                   @Override
                   public void CloseProgressBar() {
                       if(!isFinishing() && !isDestroyed() && dialog.isShowing()){
                           dialog.dismiss();
                       }
                   }

                   @Override
                   public void datos(String resp) {
                       if (isFinishing() || isDestroyed()) return;
                       if (resp != null && !resp.contains("Error en servicio") && !resp.trim().isEmpty()) {
                           ReporteGeneralFragment fragment = ReporteGeneralFragment.newInstance(resp, "");
                           getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, fragment).commitAllowingStateLoss();
                       } else {
                           Toast.makeText(getApplicationContext(), resp != null && !resp.isEmpty() ? resp : "No se pudo cargar el reporte.", Toast.LENGTH_LONG).show();
                       }
                   }
               });
               service.execute();

           } catch (Exception e) {
               Toast.makeText(this,"Error: "+e.getMessage(),Toast.LENGTH_LONG).show();
           }
   }


    private void GenerarReporteOperacionVenta(){
        try {
            GenerarReporteOperacionVenta service = new GenerarReporteOperacionVenta(this);
            Dialog dialog = new Dialog(this, R.style.CustomAlertDialog);
            dialog.setContentView(R.layout.custom_dialog);
            dialog.setCancelable(true);
            service.setAsyncTaskListener(new AsyncTaskListener() {
                @Override
                public void showProgressBar() {
                    if(!isFinishing() && !isDestroyed() && !dialog.isShowing()){
                        dialog.show();
                    }
                }

                @Override
                public void CloseProgressBar() {
                    if(!isFinishing() && !isDestroyed() && dialog.isShowing()){
                        dialog.dismiss();
                    }
                }

                @Override
                public void datos(String resp) {
                    if (isFinishing() || isDestroyed()) return;
                    if (resp != null && !resp.contains("Error en servicio") && !resp.trim().isEmpty()) {
                        OperacionVentasFragment fragment = OperacionVentasFragment.newInstance(resp, "");
                        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, fragment).commitAllowingStateLoss();
                    } else {
                        Toast.makeText(getApplicationContext(), resp != null && !resp.isEmpty() ? resp : "No se pudo cargar el reporte.", Toast.LENGTH_LONG).show();
                    }
                }
            });
            service.execute();

        } catch (Exception e) {
            Toast.makeText(this,"Error: "+e.getMessage(),Toast.LENGTH_LONG).show();
        }

    }



   public interface AsyncTaskListener {
        void showProgressBar();
        void CloseProgressBar();
        void datos(String result);
    }


    public interface AsyncTaskListener2 {
        void datos(String result);
    }

}