package com.andrey.fcs.data

import android.content.Context
import org.json.JSONObject

class PrefsManager(context: Context) {

    private val prefs= context.getSharedPreferences("fcs_prefs", Context.MODE_PRIVATE)

    //1. CARPETAS EN JSON
    fun getFolders(): JSONObject{
        val jsonString = prefs.getString("folders", "{}") ?: "{}"
        return JSONObject(jsonString)
    }
    fun saveFolders(json: JSONObject){
        prefs.edit().putString("folders", json.toString()).apply()
    }

    //2. FAVORITOS EN JSON
    fun getFavorites(): JSONObject {
        val jsonString = prefs.getString("favorites", "{}") ?: "{}"
        return JSONObject(jsonString)
    }

    fun saveFavorites(json: JSONObject){
        prefs.edit().putString("favorites", json.toString()).apply()
    }

    // Función para que haya siempre un folder por defecto para los csv
    fun ensureDefaultFolders(){
        val folders = getFolders()

        //Si ya hay carpetas, no hace nada
        if(folders.length()>0) return

        //Se crea la estructura inicial vacia
        val default = JSONObject()
        default.put("General", org.json.JSONArray()) //carpeta por defecto

        saveFolders(default)
    }

    fun ensureDefaultFavorites(){
        val favorites=getFavorites()

        //Si ya hay favoritos, no hace nada
        if(favorites.length()>0) return

        //Crear estructura inicial vacía
        val default=JSONObject()

        saveFavorites(default)
    }

    fun createFolder(folderName: String){
        val folders = getFolders()

        if(!folders.has(folderName)){
            folders.put(folderName, org.json.JSONArray())
            saveFolders(folders)
        }
    }

    fun addFileToFolder(folderName: String, fileName: String) {
        val folders = getFolders()

        if(!folders.has(folderName))return

        val array = folders.getJSONArray(folderName)

        //Evitar duplicados

        for(i in 0 until array.length()){
            if(array.getString(i) == fileName){
                return //si ya existe -> no hacemos nada
            }
        }
        //Si no existe, lo añadimos
        array.put(fileName)
        saveFolders(folders)
    }

    fun moveFile(oldFolder: String, newFolder: String, fileName: String) {
        val folders = getFolders()

        if(!folders.has(oldFolder) || !folders.has(newFolder)) return

        val oldArray = folders.getJSONArray(oldFolder)
        val newArray = folders.getJSONArray(newFolder)

        //Quitar de la carpeta antigua
        for(i in 0 until oldArray.length()){
            if(oldArray.getString(i) == fileName){
                oldArray.remove(i)
                break
            }
        }
        newArray.put(fileName)

        saveFolders(folders)
    }

    fun removeFile(folderName: String, fileName: String){
        val folders=getFolders()

        if(!folders.has(folderName)) return

        val array = folders.getJSONArray(folderName)

        for( i in 0 until array.length()){
            if(array.getString(i) == fileName) {
                array.remove(i)
                break
            }
        }
        saveFolders(folders)
    }

    fun deleteFolder(folderName: String){
        val folders= getFolders()

        if(folders.has(folderName)){
            folders.remove(folderName)
            saveFolders(folders)
        }
    }

    fun getFavoritesForFile(folderName: String, fileName: String): MutableList<Int>{
        val favorites = getFavorites()
        val key="$folderName/$fileName"

        if(!favorites.has(key)){
            return mutableListOf()
        }

        val array=favorites.getJSONArray(key)
        val list = mutableListOf<Int>()

        for(i in 0 until array.length()){
            list.add(array.getInt(i))
        }
        return list
    }

    fun addFavorite(folderName: String, fileName: String, index: Int){
        val favorites = getFavorites()
        val key = "$folderName/$fileName"

        val array= if(favorites.has(key)){
            favorites.getJSONArray(key)
        }else{
            org.json.JSONArray()
        }

        //EVITAR DUPLICADOS
        for(i in 0 until array.length()){
            if(array.getInt(i)==index)return
        }

        array.put(index)
        favorites.put(key, array)
        saveFavorites(favorites)
    }

    fun removeFavorite(folderName: String, fileName: String, index: Int){
        val favorites = getFavorites()
        val key="$folderName/$fileName"

        if(!favorites.has(key)) return

        val array = favorites.getJSONArray(key)

        for(i in 0 until array.length()){
            if(array.getInt(i)==index){
                array.remove(i)
                break
            }
        }
        //Si se queda vacío, eliminamos el grupo de favoritos para evitar acumular basura
        if (array.length() == 0) {
            favorites.remove(key)
        }

        saveFavorites(favorites)
    }
}