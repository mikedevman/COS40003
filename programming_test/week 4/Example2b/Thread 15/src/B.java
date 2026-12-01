
public class B extends Thread{

	//----- Modifications-------
	//add an array of integer here
	int myArray[];
	
	//add a constructor here. Constructor gets an integer array
	//and put it in the class.
	public B(int input[])
	{
		this.myArray = input;
	}
	
	//Run should loop through the array to find the maximum
	public void run()
	{
		int max = Integer.MIN_VALUE;
		for (int i = 0; i<myArray.length; i++) {
			if (max < myArray[i]) {
				max = myArray[i];
			}
		}

		System.out.println("Max is "+ max);
	}
}

